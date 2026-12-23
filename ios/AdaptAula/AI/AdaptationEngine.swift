import Foundation

/// Reglas pedagógicas. Lo que se puede hacer sin IA se hace sin IA, y la IA trabaja bloque a bloque.
struct AdaptationEngine: Sendable {
    var model: (any TextModel)?

    func adapt(_ raw: String, supports: Set<Support>, course: Int, drop: Int, pictograms: Bool = false, pages: [Data] = [],
               progress: @Sendable (Double) async -> Void = { _ in }) async throws -> Worksheet {
        let source = SheetParser.parse(raw)
        let layout = SheetLayout.make(for: supports)
        let rules = Self.rules(supports: supports, course: course, drop: drop)
        let context = source.paragraphs.joined(separator: "\n")
        let steps = Double(source.paragraphs.count + source.questions.count + 2)
        var done = 0.0
        var blocks: [Block] = []

        for paragraph in source.paragraphs {
            try Task.checkCancellation()
            var block = Block(kind: .text, text: SheetParser.sentences(paragraph).joined(separator: "\n"), source: paragraph)
            if let model {
                do {
                    block.text = try await model.rewrite(paragraph, rules: rules).joined(separator: "\n")
                } catch is CancellationError { throw CancellationError() } catch { block.needsReview = true }
            }
            blocks.append(block)
            done += 1
            await progress(done / steps)
        }

        for question in source.questions {
            try Task.checkCancellation()
            var block = Block(kind: .question, text: question.text, options: question.options, source: question.text,
                              answerLines: question.options.isEmpty ? 2 : 0)
            if let model {
                do {
                    let draft = try await model.question(question.text, format: .open, context: context, rules: rules)
                    // En un problema las cifras no se tocan: si la IA las cambia, se queda el original.
                    if SheetGuard.numberWarning(from: question.text, to: draft.text) == nil {
                        block.text = draft.text
                    } else {
                        block.needsReview = true
                    }
                } catch is CancellationError { throw CancellationError() } catch { block.needsReview = true }
            }
            blocks.append(block)
            done += 1
            await progress(done / steps)
        }

        var sheet = Worksheet(title: source.title, course: course, drop: model == nil ? 0 : drop, supports: supports,
                              blocks: blocks, layout: layout, original: raw, pages: pages)
        if let model {
            if supports.contains(.dyslexia) || supports.contains(.easyRead), !context.isEmpty,
               let terms = try? await model.glossary(for: context, rules: rules) {
                sheet.blocks.insert(Block(kind: .glossary, text: terms.joined(separator: "\n")), at: 0)
            }
            await progress((done + 1) / steps)
            if supports.contains(.easyRead), !source.questions.isEmpty,
               let example = try? await model.example(for: source.questions.map(\.text), rules: rules) {
                sheet.blocks.insert(Block(kind: .example, text: example), at: Self.firstQuestion(in: sheet.blocks))
            }
        }
        try Task.checkCancellation()
        if supports.contains(.autism) { sheet.blocks.insert(Self.plan(for: sheet.blocks), at: 0) }
        if pictograms { sheet.addPictograms() }
        sheet.changes = Self.summary(of: sheet, usedAI: model != nil)
        await progress(1)
        return sheet
    }

    // MARK: Cambios pedidos por el docente

    func propose(_ command: SheetCommand, on sheet: Worksheet) async throws -> Proposal {
        var next = sheet
        var changed: Set<UUID> = []
        switch command {
        case .pictograms:
            next.addPictograms()
            changed = Set(next.blocks.filter { !sheet.blocks.contains($0) }.map(\.id))
            guard !changed.isEmpty else { throw AdaptError.noPictogramsFound }
        case .noPictograms:
            for index in next.blocks.indices { next.blocks[index].pictograms = [] }
        case .biggerText:
            guard sheet.layout.fontSize < 22 else { throw AdaptError.nothingToChange }
            next.layout.fontSize += 2
            next.layout.lineSpacing += 1
        case .moreSpace:
            for index in next.blocks.indices where next.blocks[index].kind == .question && next.blocks[index].options.isEmpty {
                next.blocks[index].answerLines += 2
                changed.insert(next.blocks[index].id)
            }
        case .steps:
            guard !(sheet.layout.numberedSteps && sheet.layout.checkboxes) else { throw AdaptError.nothingToChange }
            next.layout.numberedSteps = true
            next.layout.checkboxes = true
        case .twoParts:
            let questions = next.blocks.indices.filter { next.blocks[$0].kind == .question }
            guard questions.count >= 2, !next.blocks.contains(where: { $0.kind == .pause }) else { throw AdaptError.nothingToChange }
            let pause = Block(kind: .pause, text: "Pausa. Descansa y sigue con la segunda parte.")
            next.blocks.insert(pause, at: questions[(questions.count + 1) / 2])
            changed = [pause.id]
        case .example:
            guard let model else { throw AdaptError.needsAI }
            let questions = sheet.blocks.filter { $0.kind == .question }.map(\.text)
            guard !questions.isEmpty else { throw AdaptError.nothingToChange }
            let block = Block(kind: .example, text: try await model.example(for: questions, rules: rules(sheet)))
            next.blocks.removeAll { $0.kind == .example }
            next.blocks.insert(block, at: Self.firstQuestion(in: next.blocks))
            changed = [block.id]
        case .glossary:
            guard let model else { throw AdaptError.needsAI }
            let text = Self.reading(sheet).isEmpty ? sheet.original : Self.reading(sheet)
            let block = Block(kind: .glossary, text: try await model.glossary(for: text, rules: rules(sheet)).joined(separator: "\n"))
            next.blocks.removeAll { $0.kind == .glossary }
            next.blocks.insert(block, at: next.blocks.first?.kind == .plan ? 1 : 0)
            changed = [block.id]
        case .simpler:
            return try await rewriteAll(sheet, title: command.name, order: "Escríbelo más fácil de leer, con palabras más conocidas.", kinds: [.text, .question])
        case .shorter:
            return try await rewriteAll(sheet, title: command.name, order: "Escríbelo más corto. Conserva las ideas que hacen falta para contestar las actividades.", kinds: [.text])
        }
        // Si la ficha ya lleva pictogramas, las partes nuevas también.
        if sheet.hasPictograms, command == .example || command == .glossary { next.addPictograms(only: changed) }
        guard next != sheet else { throw AdaptError.nothingToChange }
        return Proposal(title: command.name, result: next, changed: changed)
    }

    func propose(_ command: BlockCommand, on id: UUID, in sheet: Worksheet) async throws -> Proposal {
        guard let index = sheet.blocks.firstIndex(where: { $0.id == id }) else { throw AdaptError.nothingToChange }
        var next = sheet
        var block = sheet.blocks[index]
        let context = Self.reading(sheet)
        let rules = rules(sheet)

        if command == .moreSpace {
            block.answerLines += 2
        } else {
            guard let model else { throw AdaptError.needsAI }
            switch command {
            case .simpler, .shorter:
                let order = command == .simpler ? "Escríbelo más sencillo." : "Escríbelo más corto."
                try await Self.rewrite(&block, order: order, model: model, context: context, rules: rules)
            case .choice, .trueFalse, .gap:
                let format: QuestionFormat = command == .choice ? .choice : command == .trueFalse ? .trueFalse : .gap
                let draft = try await model.question(block.source ?? block.text, format: format, context: context, rules: rules)
                block.setText(draft.text)
                block.options = draft.options
                block.answerLines = 0
            case .hint:
                block.hint = try await model.hint(for: block.text, context: context, rules: rules)
            case .moreSpace:
                break
            }
            block.needsReview = false
        }
        next.blocks[index] = block
        guard next != sheet else { throw AdaptError.nothingToChange }
        return Proposal(title: command.name, result: next, changed: [id], warnings: Self.warnings(from: sheet, to: next, ids: [id]))
    }

    /// Petición libre. Con un bloque elegido cambia solo ese bloque.
    func propose(instruction: String, on id: UUID?, in sheet: Worksheet) async throws -> Proposal {
        if id == nil, let command = SheetCommand.match(instruction) {
            return try await propose(command, on: sheet)
        }
        let order = "Haz este cambio que pide el maestro: \(instruction.prefix(300)). Si el cambio no afecta a este texto, déjalo igual."
        let kinds: Set<BlockKind> = [.text, .question, .glossary, .example, .plan, .pause]
        return try await rewriteAll(sheet, title: instruction, order: order, kinds: id == nil ? [.text, .question] : kinds, only: id)
    }

    // MARK: Piezas

    private func rewriteAll(_ sheet: Worksheet, title: String, order: String, kinds: Set<BlockKind>, only id: UUID? = nil) async throws -> Proposal {
        guard let model else { throw AdaptError.needsAI }
        var next = sheet
        var changed: Set<UUID> = []
        var failure: Error?
        for index in sheet.blocks.indices where kinds.contains(sheet.blocks[index].kind) && (id == nil || sheet.blocks[index].id == id) {
            try Task.checkCancellation()
            var block = sheet.blocks[index]
            do {
                try await Self.rewrite(&block, order: order, model: model, context: Self.reading(sheet), rules: rules(sheet))
            } catch is CancellationError { throw CancellationError() } catch { failure = error; continue }
            guard block.text != sheet.blocks[index].text else { continue }
            block.needsReview = false
            next.blocks[index] = block
            changed.insert(block.id)
        }
        guard !changed.isEmpty else { throw failure ?? AdaptError.nothingToChange }
        var warnings = Self.warnings(from: sheet, to: next, ids: changed)
        if failure != nil { warnings.append("Alguna parte se ha quedado como estaba.") }
        return Proposal(title: title, result: next, changed: changed, warnings: warnings)
    }

    private static func rewrite(_ block: inout Block, order: String, model: any TextModel, context: String, rules: [String]) async throws {
        if block.kind == .question {
            // Aquí el enunciado se trata como texto para no perder el formato que ya tenga (huecos, opciones).
            block.setText(try await model.rewrite(block.text, rules: rules + [order, "Es el enunciado de una actividad. Pide lo mismo y no la contestes."]).joined(separator: " "))
        } else {
            block.setText(try await model.rewrite(block.text, rules: rules + [order]).joined(separator: "\n"))
        }
    }

    private func rules(_ sheet: Worksheet) -> [String] {
        Self.rules(supports: sheet.supports, course: sheet.course, drop: sheet.drop)
    }

    static func rules(supports: Set<Support>, course: Int, drop: Int) -> [String] {
        let target = Course.lowered(course, by: drop)
        var rules = Support.allCases.filter(supports.contains).map(\.rule)
        if target < course {
            rules.append("Adapta el contenido y el vocabulario al nivel de \(Course.all[target]).")
        } else {
            rules.append("El nivel es \(Course.all[course]). No bajes el contenido, solo hazlo más accesible.")
        }
        if Course.isSecondary(course) { rules.append("El alumno es adolescente. El tono debe ser adulto y sobrio.") }
        return rules
    }

    static func reading(_ sheet: Worksheet) -> String {
        sheet.blocks.filter { $0.kind == .text }.map(\.text).joined(separator: "\n")
    }

    private static func firstQuestion(in blocks: [Block]) -> Int {
        blocks.firstIndex { $0.kind == .question } ?? blocks.count
    }

    private static func plan(for blocks: [Block]) -> Block {
        let questions = blocks.filter { $0.kind == .question }.count
        var lines: [String] = []
        if blocks.contains(where: { $0.kind == .text }) { lines.append("Leer el texto.") }
        if questions > 0 { lines.append(questions == 1 ? "Hacer 1 actividad." : "Hacer \(questions) actividades.") }
        lines.append("Entregar la ficha. He terminado.")
        return Block(kind: .plan, text: lines.enumerated().map { "\($0.offset + 1). \($0.element)" }.joined(separator: "\n"))
    }

    private static func warnings(from before: Worksheet, to after: Worksheet, ids: Set<UUID>) -> [String] {
        ids.compactMap { id in
            guard let old = before.blocks.first(where: { $0.id == id }), let new = after.blocks.first(where: { $0.id == id }) else { return nil }
            return SheetGuard.numberWarning(from: old.text, to: ([new.text] + new.options).joined(separator: " "))
        }
    }

    private static func summary(of sheet: Worksheet, usedAI: Bool) -> [String] {
        var items: [String] = []
        if usedAI { items.append("Textos y enunciados más claros") } else { items.append("Una idea por línea, con las palabras del original") }
        if sheet.supports.contains(.dyslexia) { items.append("Letra más grande y separada") }
        if sheet.supports.contains(.adhd) { items.append("Pasos numerados con casilla de hecho") }
        if sheet.supports.contains(.autism) { items.append("Un guion con lo que hay que hacer") }
        if sheet.blocks.contains(where: { $0.kind == .glossary }) { items.append("Palabras difíciles explicadas") }
        if sheet.blocks.contains(where: { $0.kind == .example }) { items.append("Un ejemplo resuelto") }
        if sheet.hasPictograms { items.append("Pictogramas de las palabras más importantes") }
        if sheet.drop > 0 { items.append("Contenido bajado a \(Course.all[Course.lowered(sheet.course, by: sheet.drop)])") }
        return items
    }
}
