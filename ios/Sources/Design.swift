import SwiftUI

extension Color {
    init(hex: Int) {
        self.init(red: Double(hex >> 16) / 255, green: Double((hex >> 8) & 255) / 255, blue: Double(hex & 255) / 255)
    }
    static let cream = Color(hex: 0xE9DCC0)
}

extension Font {
    static func serif(_ size: CGFloat, _ weight: Weight = .regular) -> Font {
        .system(size: size, weight: weight, design: .serif)
    }
}

struct Palette: EnvironmentKey {
    static let defaultValue = Palette(lamp: false)
    let lamp: Bool
    var background: Color { Color(hex: lamp ? 0x140C07 : 0x241811) }
    var accent: Color { Color(hex: lamp ? 0xD9A441 : 0x71202A) }
    var contrast: Color { Color(hex: lamp ? 0x2B1D12 : 0xFFF8E8) }
    var paper: Color { Color(hex: lamp ? 0x2B1D12 : 0xF4EAD0) }
    var panel: Color { Color(hex: lamp ? 0x49321E : 0xECDCBA) }
    var ink: Color { Color(hex: lamp ? 0xEFDFC2 : 0x2C2015) }
    var muted: Color { Color(hex: lamp ? 0xDCC69E : 0x55402A) }
    var secondary: Color { Color(hex: lamp ? 0xE5A58D : 0x7A5A12) }
    var rule: Color { Color(hex: lamp ? 0x8A6A33 : 0xB08D3E) }
    var gold: Color { Color(hex: lamp ? 0xD9A441 : 0xCDB277) }
}

extension EnvironmentValues {
    var palette: Palette {
        get { self[Palette.self] }
        set { self[Palette.self] = newValue }
    }
}

struct Lotus: View {
    @Environment(\.palette) private var p
    var body: some View {
        HStack(spacing: 10) {
            Rectangle().frame(height: 1)
            ZStack {
                ForEach([-38, 38, 0], id: \.self) { angle in
                    Path { path in
                        path.move(to: CGPoint(x: 17, y: 22))
                        path.addQuadCurve(to: CGPoint(x: 17, y: 0), control: CGPoint(x: 9, y: 10))
                        path.addQuadCurve(to: CGPoint(x: 17, y: 22), control: CGPoint(x: 25, y: 10))
                    }
                    .stroke(lineWidth: 1.3)
                    .scaleEffect(angle == 0 ? 1 : 0.8, anchor: .bottom)
                    .rotationEffect(.degrees(Double(angle)), anchor: .bottom)
                }
                Path { path in
                    path.move(to: CGPoint(x: 2, y: 18))
                    path.addQuadCurve(to: CGPoint(x: 32, y: 18), control: CGPoint(x: 17, y: 27))
                }.stroke(lineWidth: 1.2)
            }.frame(width: 34, height: 22)
            Rectangle().frame(height: 1)
        }
        .foregroundColor(p.rule).accessibilityHidden(true)
    }
}

struct Leaf<Content: View>: View {
    @Environment(\.palette) private var p
    @ViewBuilder var content: () -> Content
    var body: some View {
        VStack(alignment: .leading, spacing: 9, content: content)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(17).foregroundColor(p.ink)
            .background(p.paper, in: RoundedRectangle(cornerRadius: 5))
            .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule, lineWidth: 1.25))
    }
}

struct Heading: View {
    @Environment(\.palette) private var p
    let title: String
    let subtitle: String
    init(_ title: String, _ subtitle: String) {
        self.title = title
        self.subtitle = subtitle
    }
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title.uppercased()).tracking(0.6).font(.serif(20, .bold)).foregroundColor(p.gold)
            Text(subtitle).font(.serif(15)).lineSpacing(3).fixedSize(horizontal: false, vertical: true)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct PrimaryButton: ButtonStyle {
    @Environment(\.palette) private var p
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.serif(16, .semibold))
            .frame(maxWidth: .infinity, minHeight: 44)
            .foregroundColor(p.contrast).background(p.accent, in: Capsule())
            .opacity(configuration.isPressed ? 0.72 : 1)
    }
}

struct Chip: View {
    @Environment(\.palette) private var p
    let title: String
    var selected = false
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(title).font(.serif(15, .semibold))
                .padding(.horizontal, 12).frame(minHeight: 38)
                .foregroundColor(selected ? p.contrast : p.ink)
                .background(selected ? p.accent : p.paper, in: RoundedRectangle(cornerRadius: 5))
                .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule.opacity(0.7)))
        }
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct SearchField: View {
    @Environment(\.palette) private var p
    let prompt: String
    @Binding var query: String
    var body: some View {
        HStack {
            Image(systemName: "magnifyingglass")
            TextField("", text: $query, prompt: Text(prompt).foregroundColor(p.muted))
                .autocorrectionDisabled().textInputAutocapitalization(.never)
                .submitLabel(.search).accessibilityLabel(prompt)
            if !query.isEmpty {
                Button { query = "" } label: {
                    Image(systemName: "xmark.circle.fill").frame(width: 36, height: 44)
                }.accessibilityLabel("Clear search")
            }
        }
        .frame(minHeight: 48).padding(.horizontal, 12)
        .foregroundColor(p.ink).tint(p.accent)
        .background(p.paper, in: RoundedRectangle(cornerRadius: 5))
        .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule))
    }
}
