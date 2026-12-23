import SwiftUI

/// Elegir a mano los pictogramas de una parte de la ficha.
struct PictogramPicker: View {
    @Environment(AppModel.self) private var app
    @Environment(\.dismiss) private var dismiss
    var block: Block
    @State private var chosen: [String] = []
    @State private var query = ""

    private var isFull: Bool { chosen.count >= PictogramLibrary.perBlock }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    if query.isEmpty {
                        section("En esta parte", chosen.compactMap(PictogramLibrary.named), empty: "Todavía no hay ninguno.")
                        let suggested = PictogramLibrary.matches(in: block.text).filter { !chosen.contains($0) }
                        if !suggested.isEmpty { section("Propuestos por el texto", suggested.compactMap(PictogramLibrary.named)) }
                    }
                    section(query.isEmpty ? "Todos" : "Resultados", PictogramLibrary.search(query), empty: "No hay ninguno con esa palabra.")
                }
                .padding(20)
                .foregroundStyle(Color.ink)
            }
            .safeAreaInset(edge: .bottom) {
                Text(isFull ? "Has llegado a \(PictogramLibrary.perBlock), el máximo por parte. Toca uno para quitarlo." : "Toca un pictograma para ponerlo o quitarlo.")
                    .font(.footnote).padding(10).frame(maxWidth: .infinity).background(.bar)
            }
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Buscar: agua, leer, perro")
            .navigationTitle("Pictogramas")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Guardar") {
                        app.setPictograms(chosen, on: block.id)
                        dismiss()
                    }
                }
            }
        }
        .onAppear { chosen = block.pictograms }
    }

    @ViewBuilder
    private func section(_ title: String, _ items: [Pictogram], empty: String = "") -> some View {
        Text(title).font(.headline).accessibilityAddTraits(.isHeader)
        if items.isEmpty { Text(empty).font(.subheadline).foregroundStyle(Color.soft) }
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 92), spacing: 10)], spacing: 10) {
            ForEach(items) { cell($0) }
        }
    }

    private func cell(_ picto: Pictogram) -> some View {
        let isOn = chosen.contains(picto.name)
        return Button {
            if isOn { chosen.removeAll { $0 == picto.name } } else if !isFull { chosen.append(picto.name) }
        } label: {
            VStack(spacing: 4) {
                if let path = PictogramLibrary.url(picto)?.path, let image = UIImage(contentsOfFile: path) {
                    Image(uiImage: image).resizable().scaledToFit().frame(height: 60)
                }
                Text(picto.name).font(.footnote.weight(.semibold)).multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity, minHeight: 96)
            .padding(6)
            .background(isOn ? Color(hex: 0xF1ECFD) : .white, in: .rect(cornerRadius: 12))
            .overlay { RoundedRectangle(cornerRadius: 12).stroke(isOn ? Color(hex: 0x6433E8) : Color.ink.opacity(0.15), lineWidth: isOn ? 2.5 : 1) }
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .disabled(isFull && !isOn)
        .accessibilityLabel(picto.name)
        .accessibilityAddTraits(isOn ? .isSelected : [])
    }
}
