import UIKit

/// La ficha ya maquetada: el PDF y dónde ha quedado cada bloque. La pantalla enseña este mismo documento.
struct SheetDocument: Sendable {
    struct Region: Sendable {
        var page: Int
        var block: UUID
        var rect: CGRect
    }

    var data: Data
    var regions: [Region]
}

/// PDF en A4. No imprime el diagnóstico ni el nivel: el alumno no debe verse señalado por su ficha.
enum PDFExporter {
    static let page = CGRect(x: 0, y: 0, width: 595.2, height: 841.8)
    static let margin: CGFloat = 48

    static func write(_ sheet: Worksheet) throws -> URL {
        let name = sheet.title.components(separatedBy: CharacterSet(charactersIn: "/\\:?%*|\"<>\n")).joined(separator: " ").prefix(60)
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(sheet.id.uuidString, isDirectory: true)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let url = folder.appendingPathComponent("\(name.isEmpty ? "Ficha" : name).pdf")
        try data(for: sheet).write(to: url, options: [.atomic, .completeFileProtection])
        return url
    }

    static func data(for sheet: Worksheet) -> Data { document(for: sheet).data }

    static func document(for sheet: Worksheet) -> SheetDocument {
        let format = UIGraphicsPDFRendererFormat()
        format.documentInfo = [kCGPDFContextTitle as String: sheet.title, kCGPDFContextCreator as String: "AdaptAula"]
        var regions: [SheetDocument.Region] = []
        let data = UIGraphicsPDFRenderer(bounds: page, format: format).pdfData { context in
            var writer = Writer(context: context, layout: sheet.layout, showsCredit: sheet.hasPictograms)
            writer.newPage()
            writer.header(sheet.title)
            var step = 1
            for block in sheet.blocks {
                writer.block = block.id
                writer.draw(block, step: &step)
            }
            writer.block = nil
            writer.showsCredit = false
            regions = writer.regions
            if sheet.attachOriginal {
                for data in sheet.pages { writer.image(data) }
            }
        }
        return SheetDocument(data: data, regions: regions)
    }

    private struct Writer {
        let context: UIGraphicsPDFRendererContext
        let layout: SheetLayout
        var showsCredit: Bool
        var y: CGFloat = 0
        var pageIndex = -1
        /// Bloque que se está dibujando.
        var block: UUID?
        var regions: [SheetDocument.Region] = []

        var width: CGFloat { page.width - margin * 2 }
        var bottom: CGFloat { page.height - margin }

        mutating func newPage() {
            context.beginPage()
            pageIndex += 1
            y = margin
            if showsCredit {
                NSAttributedString(string: PictogramLibrary.credit, attributes: [.font: UIFont.systemFont(ofSize: 7), .foregroundColor: UIColor.darkGray])
                    .draw(at: CGPoint(x: margin, y: page.height - 30))
            }
        }

        /// Apunta que el bloque actual ocupa esta franja de la página.
        mutating func mark(_ top: CGFloat, _ bottom: CGFloat) {
            guard let block else { return }
            let rect = CGRect(x: margin - 8, y: top - 4, width: width + 16, height: bottom - top + 8)
            if let last = regions.indices.last, regions[last].block == block, regions[last].page == pageIndex {
                regions[last].rect = regions[last].rect.union(rect)
            } else {
                regions.append(.init(page: pageIndex, block: block, rect: rect))
            }
        }

        func attributes(bold: Bool = false, scale: CGFloat = 1) -> [NSAttributedString.Key: Any] {
            let style = NSMutableParagraphStyle()
            style.lineSpacing = layout.lineSpacing
            style.paragraphSpacing = layout.lineSpacing
            return [.font: UIFont.systemFont(ofSize: layout.fontSize * scale, weight: bold ? .semibold : .regular),
                    .kern: layout.tracking, .paragraphStyle: style, .foregroundColor: UIColor.black]
        }

        func height(_ text: NSAttributedString, width: CGFloat) -> CGFloat {
            ceil(text.boundingRect(with: CGSize(width: width, height: .greatestFiniteMagnitude),
                                   options: [.usesLineFragmentOrigin, .usesFontLeading], context: nil).height)
        }

        /// Lo que va a ocupar `text`, con las mismas cuentas.
        func textHeight(_ string: String, bold: Bool = false, inset: CGFloat = 0) -> CGFloat {
            string.components(separatedBy: "\n").filter { !$0.isEmpty }.reduce(0) {
                $0 + height(NSAttributedString(string: $1, attributes: attributes(bold: bold)), width: width - inset * 2) + layout.lineSpacing
            }
        }

        /// Escribe línea a línea para que un texto largo pase de página sin cortarse.
        mutating func text(_ string: String, bold: Bool = false, inset: CGFloat = 0) {
            for line in string.components(separatedBy: "\n") where !line.isEmpty {
                let text = NSAttributedString(string: line, attributes: attributes(bold: bold))
                let size = height(text, width: width - inset * 2)
                if y + size > bottom { newPage() }
                text.draw(with: CGRect(x: margin + inset, y: y, width: width - inset * 2, height: size + 2),
                          options: [.usesLineFragmentOrigin, .usesFontLeading], context: nil)
                mark(y, y + size)
                y += size + layout.lineSpacing
            }
        }

        mutating func header(_ title: String) {
            let small: [NSAttributedString.Key: Any] = [.font: UIFont.systemFont(ofSize: 11), .foregroundColor: UIColor.black]
            NSAttributedString(string: "Nombre: ______________________________        Fecha: ______________", attributes: small)
                .draw(at: CGPoint(x: margin, y: y))
            y += 30
            let text = NSAttributedString(string: title, attributes: attributes(bold: true, scale: 1.5))
            let size = height(text, width: width)
            text.draw(with: CGRect(x: margin, y: y, width: width, height: size + 2), options: [.usesLineFragmentOrigin, .usesFontLeading], context: nil)
            y += size + 14
        }

        mutating func draw(_ block: Block, step: inout Int) {
            switch block.kind {
            case .plan: box("Qué voy a hacer", block, fill: UIColor(red: 0.945, green: 0.925, blue: 0.992, alpha: 1))
            case .glossary: box("Palabras clave", block, fill: UIColor(red: 0.89, green: 0.96, blue: 0.953, alpha: 1))
            case .example: box("Ejemplo", block, fill: UIColor(red: 1, green: 0.953, blue: 0.788, alpha: 1))
            case .pause: rule(); pictograms(block.pictograms); text(block.text, bold: true); rule()
            case .text:
                if layout.numberedSteps { heading("Paso \(step). Lee"); step += 1 }
                pictograms(block.pictograms)
                text(block.text)
                y += 10
            case .question:
                question(block, step: &step)
            }
        }

        mutating func question(_ block: Block, step: inout Int) {
            // Enunciado y espacio de respuesta van juntos en la misma página.
            let body = NSAttributedString(string: ([block.text] + block.options + [block.hint ?? ""]).joined(separator: "\n"), attributes: attributes(bold: true))
            let needed = height(body, width: width) + CGFloat(block.answerLines) * 28 + 40 + (block.pictograms.isEmpty ? 0 : Self.pictogramRow)
            if y + needed > bottom, needed < bottom - margin { newPage() }
            heading(layout.numberedSteps ? "Paso \(step). Contesta" : "Actividad \(step)")
            step += 1
            pictograms(block.pictograms)
            text(block.text, bold: true)
            if let hint = block.hint { text("Pista: \(hint)") }
            for option in block.options { text("☐  \(option)", inset: 8) }
            for _ in 0..<block.answerLines {
                if y + 28 > bottom { newPage() }
                mark(y, y + 26)
                y += 26
                line(at: y)
            }
            y += 18
        }

        mutating func heading(_ title: String) {
            if y + 60 > bottom { newPage() }
            let text = NSAttributedString(string: title, attributes: [.font: UIFont.systemFont(ofSize: 12, weight: .bold), .foregroundColor: UIColor.darkGray])
            text.draw(at: CGPoint(x: margin, y: y))
            if layout.checkboxes {
                let done = NSAttributedString(string: "Hecho", attributes: [.font: UIFont.systemFont(ofSize: 11)])
                done.draw(at: CGPoint(x: page.width - margin - 56, y: y))
                UIColor.black.setStroke()
                UIBezierPath(roundedRect: CGRect(x: page.width - margin - 16, y: y, width: 14, height: 14), cornerRadius: 3).stroke()
            }
            mark(y, y + 16)
            y += 20
        }

        static let pictogramRow: CGFloat = 78

        /// Una fila con el dibujo y su palabra debajo.
        mutating func pictograms(_ names: [String], inset: CGFloat = 0) {
            let found = names.prefix(PictogramLibrary.perBlock).compactMap(PictogramLibrary.named)
            guard !found.isEmpty else { return }
            if y + Self.pictogramRow > bottom { newPage() }
            let cell = (width - inset * 2) / CGFloat(PictogramLibrary.perBlock)
            let centered = NSMutableParagraphStyle()
            centered.alignment = .center
            centered.lineBreakMode = .byTruncatingTail
            for (index, picto) in found.enumerated() {
                let x = margin + inset + cell * CGFloat(index)
                if let path = PictogramLibrary.url(picto)?.path, let image = UIImage(contentsOfFile: path) {
                    image.draw(in: CGRect(x: x + (cell - 52) / 2, y: y, width: 52, height: 52))
                }
                (picto.name as NSString).draw(in: CGRect(x: x, y: y + 54, width: cell, height: 15),
                                              withAttributes: [.font: UIFont.systemFont(ofSize: 11, weight: .medium), .paragraphStyle: centered])
            }
            mark(y, y + 70)
            y += Self.pictogramRow
        }

        mutating func box(_ title: String, _ block: Block, fill: UIColor) {
            let content = block.text
            var size = 20 + textHeight(title, bold: true, inset: 14) + textHeight(content, inset: 14)
            if !block.pictograms.isEmpty { size += Self.pictogramRow }
            if y + size > bottom, size < bottom - margin { newPage() }
            if y + size <= bottom {
                UIColor(white: 0.45, alpha: 1).setStroke()
                fill.setFill()
                let frame = UIBezierPath(roundedRect: CGRect(x: margin, y: y, width: width, height: size), cornerRadius: 8)
                frame.fill()
                frame.stroke()
                mark(y, y + size)
            }
            y += 12
            let start = y
            text(title, bold: true, inset: 14)
            pictograms(block.pictograms, inset: 14)
            text(content, inset: 14)
            y = max(y, start + size - 12) + 16
        }

        mutating func rule() {
            y += 4
            mark(y, y + 1)
            line(at: y)
            y += 12
        }

        func line(at y: CGFloat) {
            let path = UIBezierPath()
            path.move(to: CGPoint(x: margin, y: y))
            path.addLine(to: CGPoint(x: page.width - margin, y: y))
            path.lineWidth = 0.8
            UIColor.gray.setStroke()
            path.stroke()
        }

        mutating func image(_ data: Data) {
            guard let image = UIImage(data: data), image.size.width > 0, image.size.height > 0 else { return }
            newPage()
            let area = page.insetBy(dx: 24, dy: 24)
            let scale = min(area.width / image.size.width, area.height / image.size.height)
            let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
            image.draw(in: CGRect(x: page.midX - size.width / 2, y: area.minY, width: size.width, height: size.height))
        }
    }
}
