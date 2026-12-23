import SwiftUI

struct ResultView: View {
    @Environment(AppModel.self) private var app
    @State private var showOriginal = false
    @State private var editing: Block?
    @State private var pdf: SharedPDF?

    private var shown: Worksheet? { app.proposal?.result ?? app.sheet }

    var body: some View {
        ScrollView {
            if let sheet = shown {
                VStack(alignment: .leading, spacing: 16) {
                    Picker("Versión", selection: $showOriginal) {
                        Text("Adaptada").tag(false)
                        Text("Original").tag(true)
                    }
                    .pickerStyle(.segmented)
                    if showOriginal { OriginalPaper(sheet: sheet) } else {
                        if sheet.hasUnreadBlocks {
                            Label("La IA no ha podido con las partes marcadas. Están como en el original.", systemImage: "exclamationmark.triangle")
                                .font(.subheadline)
                                .padding(12)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(Color.sun.opacity(0.6), in: .rect(cornerRadius: 12))
                        }
                        SheetPaper(sheet: sheet, selected: app.selected, changed: app.proposal?.changed ?? []) { id in
                            guard app.proposal == nil, !app.isThinking else { return }
                            app.selected = app.selected == id ? nil : id
                        }
                        details(sheet)
                    }
                }
                .padding(20)
            }
        }
        .scrollDismissesKeyboard(.interactively)
        .background { PastelBackground() }
        .safeAreaInset(edge: .bottom) { if !showOriginal { AssistantBar(edit: { editing = $0 }) } }
        .navigationTitle("Tu ficha")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                Button("Deshacer", systemImage: "arrow.uturn.backward") { app.undo() }.disabled(!app.canUndo)
                Button("Compartir PDF", systemImage: "square.and.arrow.up") { share() }.disabled(app.proposal != nil || app.isThinking)
            }
        }
        .sheet(item: $editing) { block in BlockEditor(block: block) }
        .sheet(item: $pdf) { file in ShareSheet(url: file.url) }
        .onDisappear {
            app.cancelWork()
            app.discard()
        }
    }

    private func share() {
        guard let sheet = app.sheet else { return }
        do { pdf = SharedPDF(url: try PDFExporter.write(sheet)) } catch { app.message = "No se ha podido crear el PDF." }
    }

    private func details(_ sheet: Worksheet) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Qué ha cambiado").font(.title3.bold()).accessibilityAddTraits(.isHeader)
            ForEach(sheet.changes, id: \.self) { Label($0, systemImage: "checkmark").font(.subheadline) }
            if !sheet.pages.isEmpty {
                Toggle(isOn: Binding(get: { sheet.attachOriginal }, set: { app.setAttachOriginal($0) })) {
                    Text("Añadir la ficha original al final").font(.subheadline.weight(.semibold))
                    Text("Útil si tiene dibujos, mapas o tablas. Comprueba que no lleve nombres.").font(.footnote)
                }
                .tint(Color(hex: 0x6433E8))
                .padding(.top, 6)
            }
            Text("Revísala antes de repartirla: la IA puede equivocarse.").font(.footnote).foregroundStyle(Color.soft).padding(.top, 4)
        }
        .foregroundStyle(Color.ink)
    }
}

/// La ficha en pantalla. Cada bloque se puede tocar.
struct SheetPaper: View {
    var sheet: Worksheet
    var selected: UUID?
    var changed: Set<UUID>
    var tap: (UUID) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(sheet.title).font(.title2.weight(.heavy)).padding(.horizontal, 10).padding(.bottom, 4).accessibilityAddTraits(.isHeader)
            ForEach(Array(sheet.blocks.enumerated()), id: \.element.id) { index, block in
                Button { tap(block.id) } label: {
                    BlockView(block: block, layout: sheet.layout, step: step(index))
                        .padding(10)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(background(block), in: .rect(cornerRadius: 10))
                        .overlay { if selected == block.id { RoundedRectangle(cornerRadius: 10).stroke(Color(hex: 0x6433E8), lineWidth: 2.5) } }
                        .contentShape(.rect)
                }
                .buttonStyle(.plain)
                .accessibilityHint("Toca para cambiar esta parte")
                .accessibilityAddTraits(selected == block.id ? .isSelected : [])
                .accessibilityIdentifier("block-\(block.kind.rawValue)")
            }
        }
        .foregroundStyle(Color.ink)
        .padding(.vertical, 16)
        .padding(.horizontal, 8)
        .background(.white, in: .rect(cornerRadius: 10))
        .overlay { RoundedRectangle(cornerRadius: 10).stroke(Color.ink, lineWidth: 2) }
    }

    /// Misma numeración que en el PDF.
    private func step(_ index: Int) -> Int {
        sheet.blocks[...index].filter { $0.kind == .question || ($0.kind == .text && sheet.layout.numberedSteps) }.count
    }

    private func background(_ block: Block) -> Color {
        if changed.contains(block.id) { return Color(hex: 0xE6DDFB) }
        if block.needsReview { return Color.sun.opacity(0.45) }
        return switch block.kind {
        case .plan: Color(hex: 0xF1ECFD)
        case .glossary: Color(hex: 0xE3F5F3)
        case .example: Color(hex: 0xFFF3C9)
        case .pause: Color.paper
        case .text, .question: .clear
        }
    }
}

private struct BlockView: View {
    var block: Block
    var layout: SheetLayout
    var step: Int
    @ScaledMetric(relativeTo: .body) private var scale = 1.0

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let heading {
                HStack {
                    Text(heading).font(.subheadline.bold())
                    Spacer()
                    if layout.checkboxes, block.kind == .question || block.kind == .text {
                        Label("Hecho", systemImage: "square").font(.footnote.weight(.semibold))
                    }
                }
            }
            Text(block.text).font(font(block.kind == .question ? .semibold : .regular)).tracking(layout.tracking).lineSpacing(layout.lineSpacing)
            if let hint = block.hint { Text("Pista: \(hint)").font(font(.regular)).foregroundStyle(Color.soft) }
            ForEach(block.options, id: \.self) { Label($0, systemImage: "square").font(font(.regular)) }
            ForEach(0..<block.answerLines, id: \.self) { _ in
                Rectangle().fill(Color(hex: 0x77757A)).frame(height: 1).padding(.top, 20)
            }
        }
        .multilineTextAlignment(.leading)
    }

    private var heading: String? {
        switch block.kind {
        case .plan: "Qué voy a hacer"
        case .glossary: "Palabras clave"
        case .example: "Ejemplo"
        case .question: layout.numberedSteps ? "Paso \(step). Contesta" : "Actividad \(step)"
        case .text: layout.numberedSteps ? "Paso \(step). Lee" : nil
        case .pause: nil
        }
    }

    private func font(_ weight: Font.Weight) -> Font { .system(size: (layout.fontSize + 3) * scale, weight: weight) }
}

private struct OriginalPaper: View {
    var sheet: Worksheet

    var body: some View {
        if sheet.pages.isEmpty {
            Text(sheet.original)
                .foregroundStyle(Color.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(16)
                .background(Color.paper, in: .rect(cornerRadius: 10))
                .overlay { RoundedRectangle(cornerRadius: 10).stroke(Color.ink, lineWidth: 2) }
        } else {
            ForEach(Array(sheet.pages.enumerated()), id: \.offset) { index, data in
                if let image = UIImage(data: data) {
                    Image(uiImage: image).resizable().scaledToFit()
                        .overlay { RoundedRectangle(cornerRadius: 4).stroke(Color.ink, lineWidth: 2) }
                        .accessibilityLabel("Página original \(index + 1)")
                }
            }
        }
    }
}

/// Escribir a la IA o elegir un cambio ya propuesto. Nada se aplica hasta aceptarlo.
private struct AssistantBar: View {
    @Environment(AppModel.self) private var app
    @State private var instruction = ""
    @FocusState private var isWriting: Bool
    var edit: (Block) -> Void

    private var block: Block? { app.sheet?.blocks.first { $0.id == app.selected } }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if app.isThinking { thinking } else if let proposal = app.proposal { review(proposal) } else { compose }
        }
        .padding(.vertical, 12)
        .foregroundStyle(Color.ink)
        .background(.white, in: .rect(topLeadingRadius: 20, topTrailingRadius: 20))
        .shadow(color: .black.opacity(0.12), radius: 14, y: -2)
        .background(alignment: .bottom) { Color.white.frame(height: 40).offset(y: 40) }
    }

    private var compose: some View {
        Group {
            HStack {
                Text(block == nil ? "Cambiar toda la ficha" : "Cambiar esta parte").font(.subheadline.bold())
                Spacer()
                if block != nil { Button("Toda la ficha") { app.selected = nil }.font(.subheadline.weight(.semibold)).underline().frame(minHeight: 32) }
                else { Text("Toca un trozo para cambiar solo eso").font(.footnote).foregroundStyle(Color.soft) }
            }
            .padding(.horizontal, 20)
            ScrollView(.horizontal) {
                HStack(spacing: 8) {
                    if let block {
                        ForEach(BlockCommand.available(for: block.kind).filter { app.hasAI || !$0.needsAI }) { command in
                            Button(command.name) { app.ask(command, on: block.id) }
                        }
                        Button("Escribir a mano", systemImage: "pencil") { edit(block) }
                        Button("Quitar", systemImage: "trash") { app.remove(block.id) }
                    } else {
                        ForEach(SheetCommand.allCases.filter { app.hasAI || !$0.needsAI }) { command in
                            Button(command.name) { app.ask(command) }
                        }
                    }
                }
                .buttonStyle(ChipButton())
                .padding(.horizontal, 20)
            }
            .scrollIndicators(.hidden)
            if app.hasAI {
                HStack(alignment: .bottom, spacing: 8) {
                    TextField("Pide un cambio con tus palabras", text: $instruction, axis: .vertical)
                        .lineLimit(1...4)
                        .focused($isWriting)
                        .submitLabel(.send)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 12)
                        .background(Color(hex: 0xF4F4F2), in: .rect(cornerRadius: 14))
                        .accessibilityIdentifier("instruction")
                    Button(action: send) {
                        Image(systemName: "arrow.up").font(.headline).foregroundStyle(.white)
                            .frame(width: 46, height: 46).background(Color.ink.opacity(canSend ? 1 : 0.35), in: .circle)
                    }
                    .disabled(!canSend)
                    .accessibilityLabel("Enviar")
                }
                .padding(.horizontal, 20)
            }
        }
    }

    private var canSend: Bool { !instruction.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    private func send() {
        isWriting = false
        app.ask(instruction)
        instruction = ""
    }

    private var thinking: some View {
        HStack(spacing: 12) {
            ProgressView()
            Text("Preparando el cambio").font(.headline)
            Spacer()
            Button("Parar") { app.cancelWork() }.buttonStyle(ChipButton())
        }
        .padding(.horizontal, 20)
    }

    private func review(_ proposal: Proposal) -> some View {
        Group {
            VStack(alignment: .leading, spacing: 4) {
                Text(proposal.title).font(.headline).lineLimit(2)
                Text(proposal.changed.isEmpty ? "Así quedaría la ficha." : "Lo cambiado está en morado.").font(.subheadline).foregroundStyle(Color.soft)
                ForEach(proposal.warnings, id: \.self) { Label($0, systemImage: "exclamationmark.triangle").font(.subheadline.weight(.semibold)) }
            }
            .padding(.horizontal, 20)
            HStack(spacing: 8) {
                Button("Descartar") { app.discard() }.buttonStyle(SecondaryButton())
                Button("Otra vez") { app.again() }.buttonStyle(SecondaryButton())
                Button("Aceptar") { app.accept() }.buttonStyle(PrimaryButton())
            }
            .padding(.horizontal, 20)
        }
    }
}

private struct BlockEditor: View {
    @Environment(AppModel.self) private var app
    @Environment(\.dismiss) private var dismiss
    var block: Block
    @State private var text = ""

    var body: some View {
        NavigationStack {
            TextEditor(text: $text)
                .padding()
                .navigationTitle("Escribir a mano")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { dismiss() } }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Guardar") {
                            app.edit(block.id, text: text.trimmingCharacters(in: .whitespacesAndNewlines))
                            dismiss()
                        }
                        .disabled(text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    }
                }
        }
        .onAppear { text = block.text }
    }
}

private struct SharedPDF: Identifiable {
    let url: URL
    var id: URL { url }
}

private struct ShareSheet: UIViewControllerRepresentable {
    var url: URL

    func makeUIViewController(context: Context) -> UIActivityViewController { UIActivityViewController(activityItems: [url], applicationActivities: nil) }
    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
