import SwiftUI

enum Screen: String, CaseIterable {
    case home = "Home", read = "Read", search = "Search", library = "Library", gita = "Gita"
    var icon: String {
        switch self {
        case .home: return "house"
        case .read: return "book"
        case .search: return "magnifyingglass"
        case .library: return "books.vertical"
        case .gita: return "text.book.closed"
        }
    }
}

enum Mode: String, Codable, CaseIterable {
    case original = "Original", text = "Text", summary = "Summary"
}

enum Appearance: String, Codable, CaseIterable {
    case parchment = "Parchment", lamp = "Evening lamp", system = "Follow the phone"
}

enum LibrarySection: String, CaseIterable {
    case contents = "Contents", people = "People", places = "Places", timeline = "Timeline"
    case family = "Family", bookmarks = "Bookmarks"
}

struct Preferences: Codable {
    var page = 1
    var mode = Mode.original
    var bookmarks = Set<Int>()
    var furthest = [Int: Int]()
    var appearance = Appearance.parchment
    var keepAwake = true
    var animations = true
    var prefetch = true
    var highQuality = false
    var size = 1
    var hindi = false
    var transliteration = true
    var chapter = 0

    mutating func reach(_ target: Int) {
        page = min(max(1, target), Book.pages.upperBound)
        let volume = Volume.containing(page)
        furthest[volume.id] = max(furthest[volume.id] ?? 0, page)
    }
}

@MainActor
final class Session: ObservableObject {
    private let defaults: UserDefaults
    @Published var saved: Preferences {
        didSet { defaults.set(try? JSONEncoder().encode(saved), forKey: "reading") }
    }
    @Published var screen = Screen.home
    @Published var section = LibrarySection.contents
    @Published var settings = false

    var page: Int { saved.page }
    var volume: Volume { Volume.containing(page) }

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        var state = defaults.data(forKey: "reading").flatMap {
            try? JSONDecoder().decode(Preferences.self, from: $0)
        } ?? Preferences()
        state.reach(state.page)
        state.bookmarks = state.bookmarks.filter(Book.pages.contains)
        state.chapter = min(17, max(0, state.chapter))
        state.size = min(2, max(0, state.size))
        saved = state
    }

    func open(_ page: Int, mode: Mode? = nil) {
        saved.reach(page)
        if let mode { saved.mode = mode }
        screen = .read
    }

    func turn(_ by: Int) { open(page + by) }

    func bookmark(_ page: Int) {
        if saved.bookmarks.contains(page) {
            saved.bookmarks.remove(page)
        } else {
            saved.bookmarks.insert(page)
        }
    }

    func library(_ section: LibrarySection) {
        self.section = section
        screen = .library
    }
}

@main
struct MahabharataApp: App {
    @StateObject private var session = Session()
    var body: some Scene {
        WindowGroup {
            ReaderRoot().environmentObject(session)
        }
    }
}

private struct ReaderRoot: View {
    @EnvironmentObject private var session: Session
    @Environment(\.colorScheme) private var systemStyle
    @Environment(\.scenePhase) private var phase
    @State private var book: Book?
    @State private var errorMessage: String?
    @State private var attempt = 0

    private var lamp: Bool {
        session.saved.appearance == .lamp || (session.saved.appearance == .system && systemStyle == .dark)
    }

    var body: some View {
        let palette = Palette(lamp: lamp)
        let keepAwake = session.saved.keepAwake && phase == .active && session.screen == .read
        VStack(spacing: 0) {
            if let book {
                Group {
                    switch session.screen {
                    case .home: Home(book: book)
                    case .read: Reader(book: book)
                    case .search: Search(book: book)
                    case .library: Library(book: book)
                    case .gita: GitaReader(chapters: book.chapters)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                if session.screen != .read { NavigationStrip() }
            } else {
                Lotus()
                Text("The Mahabharata").font(.serif(34, .bold)).padding(.vertical)
                if let errorMessage {
                    Text("The book could not be opened. \(errorMessage)").multilineTextAlignment(.center)
                    Button("Try again") { attempt += 1 }.padding()
                } else {
                    ProgressView("Opening all 3,723 pages…").tint(.cream)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(palette.background.ignoresSafeArea())
        .foregroundColor(.cream)
        .font(.serif(16))
        .buttonStyle(.plain)
        .tint(palette.gold)
        .environment(\.palette, palette)
        .environment(\.colorScheme, lamp ? .dark : .light)
        .sheet(isPresented: $session.settings) {
            Settings()
                .environment(\.palette, palette)
                .environment(\.colorScheme, lamp ? .dark : .light)
        }
        .onChange(of: keepAwake) { UIApplication.shared.isIdleTimerDisabled = $0 }
        .task(id: attempt) {
            errorMessage = nil
            do { book = try await Book.load() }
            catch { errorMessage = error.localizedDescription }
        }
    }
}

private struct NavigationStrip: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    var body: some View {
        HStack(spacing: 0) {
            ForEach(Screen.allCases, id: \.self) { item in
                let selected = session.screen == item
                Button {
                    if item == .library { session.library(.contents) }
                    else { session.screen = item }
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: item.icon)
                            .font(.system(size: 19))
                            .frame(width: 54, height: 30)
                            .background(selected ? p.panel : Color.clear, in: Capsule())
                            .overlay(alignment: .topTrailing) {
                                if item == .library && !session.saved.bookmarks.isEmpty {
                                    Text(String(session.saved.bookmarks.count))
                                        .font(.system(size: 11, weight: .bold))
                                        .padding(3).background(Color.red, in: Capsule()).foregroundColor(.white)
                                }
                            }
                        Text(item.rawValue).font(.serif(13, selected ? .bold : .regular))
                    }
                    .frame(maxWidth: .infinity).contentShape(Rectangle())
                }
                .accessibilityLabel(item.rawValue)
                .accessibilityIdentifier("nav-" + item.rawValue)
                .foregroundColor(selected ? p.accent : p.ink)
            }
        }
        .padding(.vertical, 8)
        .background(p.paper.ignoresSafeArea(edges: .bottom))
        .overlay(alignment: .top) { p.rule.frame(height: 1) }
    }
}
