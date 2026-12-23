import PDFKit
import SwiftUI

/// Las páginas reales del PDF. Encima de cada bloque hay un botón invisible para poder tocarlo.
struct SheetPreview: View {
    var sheet: Worksheet
    var selected: UUID?
    var changed: Set<UUID>
    @Binding var zoom: Double
    var tap: (UUID) -> Void

    @State private var pages: [UIImage] = []
    @State private var regions: [SheetDocument.Region] = []
    @State private var width = 0.0
    @GestureState private var pinch = 1.0

    private var scale: Double { min(max(zoom * pinch, 1), 3) }

    var body: some View {
        ScrollView(.horizontal) {
            VStack(spacing: 14) {
                ForEach(pages.indices, id: \.self) { index in page(index) }
            }
            .padding(.bottom, 6)
        }
        .scrollDisabled(scale <= 1)
        .scrollClipDisabled()
        .scrollIndicators(.hidden)
        .frame(minHeight: pages.isEmpty ? 420 : nil)
        .overlay { if pages.isEmpty { ProgressView() } }
        .onGeometryChange(for: Double.self) { Double($0.size.width) } action: { width = $0 }
        .simultaneousGesture(MagnifyGesture()
            .updating($pinch) { value, state, _ in state = value.magnification }
            .onEnded { zoom = min(max(zoom * $0.magnification, 1), 3) })
        .task(id: sheet) { await render() }
    }

    private func page(_ index: Int) -> some View {
        let ratio = width * scale / Double(PDFExporter.page.width)
        return Image(uiImage: pages[index])
            .resizable()
            .frame(width: PDFExporter.page.width * ratio, height: PDFExporter.page.height * ratio)
            .background(.white)
            .accessibilityHidden(true)
            .overlay(alignment: .topLeading) {
                // Sin esta pila los botones se centran entre ellos y quedan más abajo que su bloque.
                ZStack(alignment: .topLeading) {
                    ForEach(regions.filter { $0.page == index }, id: \.block) { region in
                        if let block = sheet.blocks.first(where: { $0.id == region.block }) { button(block, region.rect, ratio) }
                    }
                }
            }
            .overlay(alignment: .bottomTrailing) {
                if pages.count > 1 { Text("\(index + 1) de \(pages.count)").font(.caption2).foregroundStyle(Color.soft).padding(8) }
            }
            .clipShape(.rect(cornerRadius: 3))
            .overlay { RoundedRectangle(cornerRadius: 3).stroke(Color.ink.opacity(0.18), lineWidth: 1) }
            .shadow(color: .black.opacity(0.16), radius: 10, y: 4)
    }

    private func button(_ block: Block, _ rect: CGRect, _ ratio: Double) -> some View {
        Button { tap(block.id) } label: {
            RoundedRectangle(cornerRadius: 6)
                .fill(tint(block))
                .blendMode(.multiply)
                .overlay { if selected == block.id { RoundedRectangle(cornerRadius: 6).stroke(Color(hex: 0x6433E8), lineWidth: 2.5) } }
                .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .frame(width: rect.width * ratio, height: rect.height * ratio)
        .offset(x: rect.minX * ratio, y: rect.minY * ratio)
        .accessibilityLabel(label(block))
        .accessibilityHint("Toca para cambiar esta parte")
        .accessibilityAddTraits(selected == block.id ? .isSelected : [])
        .accessibilityIdentifier("block-\(block.kind.rawValue)")
    }

    private func tint(_ block: Block) -> Color {
        if changed.contains(block.id) { return Color(hex: 0xE1D6FB) }
        return block.needsReview ? Color(hex: 0xFFEFB0) : .clear
    }

    private func label(_ block: Block) -> String {
        var parts = [block.text] + block.options
        if let hint = block.hint { parts.append("Pista: \(hint)") }
        if !block.pictograms.isEmpty { parts.append("Pictogramas: \(block.pictograms.joined(separator: ", "))") }
        return parts.joined(separator: "\n")
    }

    private func render() async {
        let sheet = sheet
        let result = await Task.detached(priority: .userInitiated) { () -> ([UIImage], [SheetDocument.Region]) in
            let document = PDFExporter.document(for: sheet)
            let pdf = PDFDocument(data: document.data)
            let size = CGSize(width: PDFExporter.page.width * 2.5, height: PDFExporter.page.height * 2.5)
            let images = (0..<(pdf?.pageCount ?? 0)).compactMap { pdf?.page(at: $0)?.thumbnail(of: size, for: .mediaBox) }
            return (images, document.regions)
        }.value
        guard !Task.isCancelled else { return }
        (pages, regions) = result
    }
}
