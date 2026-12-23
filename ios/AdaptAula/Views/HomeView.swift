import PhotosUI
import SwiftUI
import UniformTypeIdentifiers

struct HomeView: View {
    @Environment(AppModel.self) private var app
    @State private var showScanner = false
    @State private var showPhotos = false
    @State private var showFiles = false
    @State private var showAbout = false
    @State private var showDownload = false
    @AppStorage("downloadOffered") private var downloadOffered = false
    @Environment(ModelDownload.self) private var download
    @State private var photos: [PhotosPickerItem] = []

    var body: some View {
        @Bindable var app = app
        NavigationStack(path: $app.path) {
            ScrollView {
                VStack(spacing: 0) {
                    brand
                    SheetsDrawing().frame(height: 210).padding(.top, 10)
                    VStack(spacing: -4) {
                        MarkedTitle(marked: "La misma ficha,", color: .clear)
                        MarkedTitle(marked: "a su medida", color: Color(hex: 0xF9B3A8))
                    }
                    .padding(.top, 14)
                    Text("Hazle una foto y elige qué necesita tu alumno.")
                        .foregroundStyle(Color.soft)
                        .multilineTextAlignment(.center)
                        .padding(.top, 10)
                    actions.padding(.top, 22)
                    if download.status != .unsupported { ModelNote().padding(.top, 14) }
                    Label("Nada sale de tu iPhone", systemImage: "lock")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(Color.soft)
                        .padding(.top, 14)
                    if !app.saved.isEmpty { recent.padding(.top, 30) }
                }
                .padding(20)
            }
            .scrollBounceBehavior(.basedOnSize)
            .background { PastelBackground() }
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: Screen.self) { screen in
                switch screen {
                case .review: ReviewView()
                case .options: OptionsView()
                case .working: WorkingView()
                case .result: ResultView()
                }
            }
        }
        .overlay { if app.isReading { ReadingOverlay() } }
        .fullScreenCover(isPresented: $showScanner) {
            DocumentScanner { images in
                showScanner = false
                if !images.isEmpty { app.read { try await TextReader.read(images: images) } }
            }
            .ignoresSafeArea()
        }
        .photosPicker(isPresented: $showPhotos, selection: $photos, maxSelectionCount: TextReader.maxPages, matching: .images)
        .onChange(of: photos) { _, items in
            guard !items.isEmpty else { return }
            photos = []
            app.read {
                var images: [UIImage] = []
                for item in items {
                    if let data = try await item.loadTransferable(type: Data.self), let image = UIImage(data: data) { images.append(image) }
                }
                return try await TextReader.read(images: images)
            }
        }
        .fileImporter(isPresented: $showFiles, allowedContentTypes: [.pdf]) { result in
            if case .success(let url) = result { app.read { try await TextReader.read(pdf: url) } }
        }
        .sheet(isPresented: $showAbout) { AboutView() }
        .sheet(isPresented: $showDownload) { ModelDownloadView() }
        .onAppear {
            if download.status == .missing, !downloadOffered { showDownload = true }
            downloadOffered = true
        }
        .alert("AdaptAula", isPresented: Binding(get: { app.message != nil }, set: { if !$0 { app.message = nil } })) {
            Button("Vale", role: .cancel) {}
        } message: {
            Text(app.message ?? "")
        }
    }

    private var brand: some View {
        HStack(spacing: 8) {
            Image("Simbolo").resizable().scaledToFit().frame(width: 34, height: 34).accessibilityHidden(true)
            Text("AdaptAula").font(.headline)
            Spacer()
            Button { showAbout = true } label: { Image(systemName: "info.circle").font(.title3).frame(width: 44, height: 44) }
                .accessibilityLabel("Información y privacidad")
        }
        .foregroundStyle(Color.ink)
    }

    private var actions: some View {
        VStack(spacing: 10) {
            if DocumentScanner.isSupported {
                Button { showScanner = true } label: { Label("Hacer foto a una ficha", systemImage: "camera") }
                    .buttonStyle(PrimaryButton())
            } else {
                Button { showPhotos = true } label: { Label("Elegir foto de una ficha", systemImage: "photo") }
                    .buttonStyle(PrimaryButton())
            }
            Menu {
                Button("Foto de la galería", systemImage: "photo") { showPhotos = true }
                Button("PDF", systemImage: "doc") { showFiles = true }
                Button("Escribir o pegar texto", systemImage: "text.cursor") { app.start(text: "") }
                Button("Probar con un ejemplo", systemImage: "sparkles") { app.start(text: Sample.text) }
            } label: {
                Text("Otras formas de empezar")
                    .font(.callout.weight(.semibold))
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .background(.white, in: .rect(cornerRadius: 14))
                    .overlay { RoundedRectangle(cornerRadius: 14).stroke(Color.ink, lineWidth: 1.5) }
            }
            .foregroundStyle(Color.ink)
        }
    }

    private var recent: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Tus fichas").font(.title3.bold()).accessibilityAddTraits(.isHeader)
            ForEach(app.saved.prefix(20)) { sheet in
                Button {
                    app.open(sheet)
                    app.path = [.result]
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(sheet.title).font(.headline).lineLimit(1)
                            Text(sheet.createdAt.formatted(date: .abbreviated, time: .shortened)).font(.subheadline).foregroundStyle(Color.soft)
                        }
                        Spacer()
                        Image(systemName: "chevron.right").accessibilityHidden(true)
                    }
                    .padding(14)
                    .background(.white, in: .rect(cornerRadius: 14))
                    .contentShape(.rect)
                }
                .buttonStyle(.plain)
                .contextMenu { Button("Borrar", systemImage: "trash", role: .destructive) { app.delete(sheet) } }
            }
        }
        .foregroundStyle(Color.ink)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

enum Sample {
    static let text = """
    La fotosíntesis

    Las plantas elaboran su propio alimento mediante un proceso denominado fotosíntesis. Para llevarlo a cabo necesitan agua y sales minerales, que absorben por las raíces, dióxido de carbono, que toman del aire por las hojas, y la energía de la luz solar. Como resultado, liberan oxígeno.

    1. Explica con tus palabras qué es la fotosíntesis.
    2. Cita tres elementos necesarios.
    3. Razona qué ocurriría si una planta no recibiera luz.
    """
}

private struct ReadingOverlay: View {
    var body: some View {
        ZStack {
            Color.white.opacity(0.85).ignoresSafeArea()
            VStack(spacing: 14) {
                ProgressView().controlSize(.large)
                Text("Leyendo la ficha").font(.headline)
            }
        }
    }
}

private struct SheetsDrawing: View {
    var body: some View {
        ZStack {
            page(.paper) {
                ForEach(0..<9, id: \.self) { _ in Capsule().fill(Color(hex: 0x8B8880)).frame(height: 3) }
            }
            .frame(width: 126, height: 164).rotationEffect(.degrees(-8)).offset(x: -72, y: 6)
            page(.white) {
                ForEach([Color.teal, .coral, .lilac], id: \.self) { color in
                    HStack {
                        RoundedRectangle(cornerRadius: 4).fill(color).stroke(Color.ink, lineWidth: 2).frame(width: 15, height: 15)
                        Capsule().fill(Color.ink).frame(width: 70, height: 5)
                    }
                    .padding(.vertical, 3)
                }
                RoundedRectangle(cornerRadius: 6).stroke(Color.ink, style: .init(lineWidth: 2, dash: [5, 4]))
            }
            .frame(width: 146, height: 188).rotationEffect(.degrees(5)).offset(x: 62)
        }
        .frame(maxWidth: .infinity)
        .accessibilityHidden(true)
    }

    private func page(_ fill: Color, @ViewBuilder content: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: 7) {
            RoundedRectangle(cornerRadius: 2).fill(Color.ink).frame(width: 74, height: 9).padding(.bottom, 4)
            content()
        }
        .padding(15)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(fill, in: .rect(cornerRadius: 6))
        .overlay { RoundedRectangle(cornerRadius: 6).stroke(Color.ink, lineWidth: 2) }
    }
}
