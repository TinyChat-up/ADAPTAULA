import SwiftUI

struct ReviewView: View {
    @Environment(AppModel.self) private var app
    @State private var names: [String] = []
    @FocusState private var isEditing: Bool

    var body: some View {
        @Bindable var app = app
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                MarkedTitle(before: "¿Se ha leído ", marked: "bien", after: "?", color: .sun)
                Text("Toca el texto para corregirlo. Pon un número delante de cada actividad.").foregroundStyle(Color.soft)
                if !names.isEmpty {
                    Label("Aparecen nombres: \(names.prefix(4).joined(separator: ", ")). Si alguno es de un alumno, bórralo.", systemImage: "person.crop.circle.badge.exclamationmark")
                        .font(.subheadline)
                        .padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.sun.opacity(0.6), in: .rect(cornerRadius: 12))
                }
                TextField("Escribe o pega aquí la ficha", text: $app.text, axis: .vertical)
                    .focused($isEditing)
                    .lineSpacing(4)
                    .frame(maxWidth: .infinity, minHeight: 260, alignment: .topLeading)
                    .padding(16)
                    .background(Color.paper, in: .rect(cornerRadius: 10))
                    .overlay { RoundedRectangle(cornerRadius: 10).stroke(Color.ink, lineWidth: 2) }
                    .accessibilityIdentifier("sheetText")
            }
            .padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .background { PastelBackground() }
        .safeAreaInset(edge: .bottom) {
            Button("Está bien, seguir") {
                isEditing = false
                app.path.append(.options)
            }
            .buttonStyle(PrimaryButton())
            .disabled(app.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .navigationTitle("Paso 1 de 2")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: app.text) {
            try? await Task.sleep(for: .milliseconds(400))
            if !Task.isCancelled { names = SheetParser.personNames(in: app.text) }
        }
    }
}

struct OptionsView: View {
    @Environment(AppModel.self) private var app

    var body: some View {
        @Bindable var app = app
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                Text("¿De qué curso es la ficha?").font(.title3.bold()).accessibilityAddTraits(.isHeader)
                courses("Primaria", Array(0..<6))
                courses("ESO", Array(6..<10))
                if app.hasAI, app.course > 0 {
                    Text("¿A qué nivel la quieres?").font(.title3.bold()).padding(.top, 12).accessibilityAddTraits(.isHeader)
                    Picker("Nivel del contenido", selection: $app.drop) {
                        Text("El mismo").tag(0)
                        ForEach(1...3, id: \.self) { drop in
                            if app.course >= drop { Text("−\(drop)").tag(drop).accessibilityLabel("\(drop) cursos menos") }
                        }
                    }
                    .pickerStyle(.segmented)
                    if app.drop > 0 {
                        Text("Contenidos de \(Course.all[Course.lowered(app.course, by: app.drop)]). Hazlo solo si lo marca su ACI.")
                            .font(.subheadline).foregroundStyle(Color.soft)
                    }
                } else if !app.hasAI {
                    ModelNote().padding(.top, 8)
                }
                Text("¿Qué necesita?").font(.title3.bold()).padding(.top, 12).accessibilityAddTraits(.isHeader)
                Text("Elige uno o varios. No sale impreso en la ficha.").font(.subheadline).foregroundStyle(Color.soft)
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 10, alignment: .top)], spacing: 10) {
                    ForEach(Support.allCases) { support in card(support) }
                    pictograms
                }
            }
            .padding(20)
            .foregroundStyle(Color.ink)
        }
        .background { PastelBackground() }
        .safeAreaInset(edge: .bottom) {
            Button("Adaptar ficha") { app.adapt() }
                .buttonStyle(PrimaryButton())
                .disabled(app.supports.isEmpty && app.drop == 0 && !app.pictograms)
                .padding(.horizontal, 20)
                .padding(.vertical, 8)
        }
        .navigationTitle("Paso 2 de 2")
        .navigationBarTitleDisplayMode(.inline)
        .onChange(of: app.course) { _, course in app.drop = min(app.drop, course) }
    }

    private func courses(_ stage: String, _ range: [Int]) -> some View {
        HStack(spacing: 6) {
            Text(stage).font(.subheadline.weight(.semibold)).frame(width: 66, alignment: .leading)
            ForEach(range, id: \.self) { index in
                let isOn = app.course == index
                Button { app.course = index } label: {
                    Text("\(index - range[0] + 1).º").font(.callout.bold())
                        .foregroundStyle(isOn ? .white : Color.ink)
                        .frame(maxWidth: 60, minHeight: 44)
                        .background(isOn ? Color.ink : .white, in: .rect(cornerRadius: 12))
                        .contentShape(.rect)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Course.all[index])
                .accessibilityAddTraits(isOn ? .isSelected : [])
            }
        }
    }

    private var pictograms: some View {
        @Bindable var app = app
        return VStack(alignment: .leading) {
            Text("Pictogramas").font(.headline).accessibilityHidden(true)
            Spacer(minLength: 4)
            Toggle(isOn: $app.pictograms) { Text(app.pictograms ? "Sí" : "No").font(.footnote) }
                .tint(Color(hex: 0x6433E8))
                .accessibilityLabel("Pictogramas")
                .accessibilityIdentifier("pictograms")
        }
        .padding(12)
        .frame(maxWidth: .infinity, minHeight: 88, alignment: .topLeading)
        .background(.white, in: .rect(cornerRadius: 16))
    }

    private func card(_ support: Support) -> some View {
        let isOn = app.supports.contains(support)
        return Button {
            if isOn { app.supports.remove(support) } else { app.supports.insert(support) }
        } label: {
            VStack(alignment: .leading, spacing: 4) {
                HStack(alignment: .top) {
                    Text(support.name).font(.headline)
                    Spacer(minLength: 4)
                    Image(systemName: isOn ? "checkmark.circle.fill" : "circle").font(.title3)
                }
                Text(support.detail).font(.footnote)
            }
            .multilineTextAlignment(.leading)
            .padding(12)
            .frame(maxWidth: .infinity, minHeight: 88, alignment: .topLeading)
            .background(support.color, in: .rect(cornerRadius: 16))
            .overlay { RoundedRectangle(cornerRadius: 16).stroke(Color.ink, lineWidth: isOn ? 2.5 : 0) }
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isOn ? .isSelected : [])
    }
}

struct WorkingView: View {
    @Environment(AppModel.self) private var app

    var body: some View {
        VStack(spacing: 22) {
            Spacer()
            MarkedTitle(before: "Adaptando ", marked: "la ficha", color: .teal)
            ProgressView(value: app.progress).tint(Color.ink).scaleEffect(y: 2)
            Text("Se hace dentro de tu iPhone. La primera ficha tarda un poco más. No salgas de la app mientras tanto.")
                .multilineTextAlignment(.center)
                .foregroundStyle(Color.soft)
            Spacer()
            Button("Cancelar") {
                app.cancelWork()
                app.path = [.review, .options]
            }
            .buttonStyle(SecondaryButton())
        }
        .padding(30)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background { PastelBackground() }
        .navigationBarBackButtonHidden()
        // Si se apaga la pantalla, iOS quita la gráfica a la app y la IA se para.
        .onAppear { UIApplication.shared.isIdleTimerDisabled = true }
        .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
    }
}

struct AboutView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(ModelDownload.self) private var download

    var body: some View {
        NavigationStack {
            List {
                Section("Privacidad") {
                    Text("La foto se lee y se adapta dentro del iPhone. AdaptAula no tiene servidor, no pide cuenta y no recoge datos.")
                    Text("Las fichas se guardan solo en este iPhone. Para borrar una, mantenla pulsada en la pantalla de inicio.")
                    Text("No escribas nombres de alumnos. La app quita las líneas de nombre y fecha, y avisa si encuentra otros.")
                }
                Section("Sobre la IA") {
                    Text("Usa Gemma 4, de Google, dentro de tu iPhone. Puede equivocarse: revisa siempre la ficha antes de repartirla.")
                    Text("AdaptAula no diagnostica ni decide medidas. Propone cambios y tú eliges.")
                    Text("La IA se descarga una vez de Hugging Face. Esa web recibe la petición de descarga, como cualquier otra, pero nunca tus fichas. Gemma 4 y el motor LiteRT-LM tienen licencia Apache 2.0.")
                    Link("Gemma 4 en Hugging Face", destination: URL(string: "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm")!)
                    Link("Licencia Apache 2.0", destination: URL(string: "https://www.apache.org/licenses/LICENSE-2.0")!)
                    if download.status == .ready {
                        Button("Borrar la IA y liberar \(download.model.size.formatted(.byteCount(style: .file)))", role: .destructive) {
                            Task {
                                await GemmaTextModel.shared.unload()
                                download.remove()
                            }
                        }
                    }
                }
                Section("Pictogramas") {
                    Text("Son de Mulberry Symbols, © Steve Lee, con licencia Creative Commons BY-SA 4.0. Se han pasado a imagen y se les ha puesto nombre en español. Los de instrucciones, como rodear o unir, son nuestros.")
                    Link("mulberrysymbols.org", destination: URL(string: "https://mulberrysymbols.org")!)
                    Link("Ver la licencia", destination: URL(string: "https://creativecommons.org/licenses/by-sa/4.0/")!)
                }
                Section { LabeledContent("Versión", value: Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "") }
            }
            .navigationTitle("AdaptAula")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Listo") { dismiss() } } }
        }
    }
}
