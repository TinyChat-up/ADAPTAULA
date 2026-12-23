import SwiftUI

/// Explica qué se descarga y cuánto ocupa antes de empezar.
struct ModelDownloadView: View {
    @Environment(ModelDownload.self) private var download
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                VStack(alignment: .leading, spacing: -4) {
                    MarkedTitle(marked: "Descarga la IA", color: .clear)
                    MarkedTitle(marked: "una sola vez", color: .teal)
                }
                Text("Es Gemma 4, una IA abierta de Google. Reescribe las fichas dentro de tu iPhone y después funciona sin internet.")
                VStack(alignment: .leading, spacing: 14) {
                    Label("Ocupa \(ModelFile.gemma.size.formatted(.byteCount(style: .file)))", systemImage: "internaldrive")
                    Label("Se descarga solo con wifi", systemImage: "wifi")
                    Label("Tus fichas no salen del iPhone", systemImage: "lock")
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(.white, in: .rect(cornerRadius: 16))
                state
            }
            .padding(24)
            .padding(.top, 16)
            .foregroundStyle(Color.ink)
        }
        .scrollBounceBehavior(.basedOnSize)
        .background { PastelBackground() }
        .safeAreaInset(edge: .bottom) { buttons.padding(.horizontal, 24).padding(.vertical, 10) }
    }

    @ViewBuilder private var state: some View {
        switch download.status {
        case .downloading, .paused:
            VStack(alignment: .leading, spacing: 10) {
                if download.progress > 0 { ProgressView(value: download.progress).tint(Color.ink).scaleEffect(y: 2) }
                Text(download.status == .paused ? "En pausa. Seguirá por donde iba." : "Descargando, \(download.progress.formatted(.percent.precision(.fractionLength(0)))). Puedes salir de la app. Si se para, comprueba el wifi y seguirá sola.")
                    .font(.subheadline)
            }
        case .checking:
            HStack(spacing: 10) { ProgressView(); Text("Comprobando que ha llegado bien") }
        case .ready:
            Label("Ya está lista.", systemImage: "checkmark.circle.fill").font(.headline)
        case .failed(let reason):
            Label(reason, systemImage: "exclamationmark.triangle").font(.headline)
        case .missing, .unsupported:
            Text("Sin ella la app cambia la letra, separa las frases y pone pictogramas, pero no reescribe los textos ni baja el nivel.")
                .font(.subheadline).foregroundStyle(Color.soft)
        }
    }

    private var buttons: some View {
        VStack(spacing: 10) {
            switch download.status {
            case .missing: Button("Descargar") { download.start() }.buttonStyle(PrimaryButton())
            case .paused: Button("Seguir") { download.start() }.buttonStyle(PrimaryButton())
            case .failed: Button("Probar otra vez") { download.start() }.buttonStyle(PrimaryButton())
            case .downloading: Button("Pausar") { download.pause() }.buttonStyle(SecondaryButton())
            case .checking, .ready, .unsupported: EmptyView()
            }
            if download.status == .ready {
                Button("Empezar") { dismiss() }.buttonStyle(PrimaryButton())
            } else {
                Button(download.status == .downloading ? "Seguir en la app" : "Ahora no") { dismiss() }
                    .font(.callout.weight(.semibold)).frame(minHeight: 44).foregroundStyle(Color.ink)
            }
        }
    }
}

/// Aviso corto en la pantalla de inicio y en las opciones mientras falta la IA.
struct ModelNote: View {
    @Environment(ModelDownload.self) private var download
    @State private var isOpen = false

    var body: some View {
        if download.status == .unsupported {
            VStack(alignment: .leading, spacing: 6) {
                Text("Adaptación básica").font(.headline)
                Text("Este iPhone no tiene memoria para la IA. La app cambia la letra, separa las frases y ordena los pasos, con las palabras del original.").font(.subheadline)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .background(Color.paper, in: .rect(cornerRadius: 12))
        } else if download.status != .ready || isOpen {
            Button { isOpen = true } label: {
                HStack(spacing: 12) {
                    Image(systemName: "arrow.down.circle").font(.title2).accessibilityHidden(true)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(title).font(.headline)
                        Text(detail).font(.subheadline)
                    }
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.right").accessibilityHidden(true)
                }
                .multilineTextAlignment(.leading)
                .padding(14)
                .background(Color.sun.opacity(0.6), in: .rect(cornerRadius: 14))
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .foregroundStyle(Color.ink)
            .accessibilityIdentifier("modelNote")
            .sheet(isPresented: $isOpen) { ModelDownloadView() }
        }
    }

    private var title: String {
        switch download.status {
        case .downloading: "Descargando la IA, \(download.progress.formatted(.percent.precision(.fractionLength(0))))"
        case .checking: "Comprobando la IA"
        case .paused: "Descarga en pausa"
        case .failed: "La descarga se ha parado"
        default: "Falta descargar la IA"
        }
    }

    private var detail: String {
        download.status == .downloading || download.status == .checking ? "Mientras, puedes hacer adaptaciones básicas." : "Hace falta para reescribir los textos y bajar el nivel."
    }
}
