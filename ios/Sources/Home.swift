import SwiftUI

struct Home: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    @State private var thumbnail: UIImage?
    let book: Book

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 18) {
                VStack(spacing: 8) {
                    HStack {
                        Spacer()
                        Button { session.settings = true } label: {
                            Image(systemName: "gearshape").font(.system(size: 20)).frame(width: 44, height: 44)
                        }.accessibilityLabel("Settings")
                    }
                    Text("BIBEK DEBROY’S TRANSLATION · PENGUIN BOOKS")
                        .font(.serif(13)).tracking(0.6).lineLimit(1).minimumScaleFactor(0.7).opacity(0.85)
                    Text("The Mahabharata").font(.serif(40, .bold)).lineLimit(1).minimumScaleFactor(0.7)
                    Text("All 3,723 pages — word for word, picture for picture.")
                        .font(.serif(18)).italic().multilineTextAlignment(.center).lineSpacing(3)
                    Lotus().padding(.top, 6)
                }
                continueCard
                HStack(spacing: 9) {
                    tile("magnifyingglass", "Search\nthe words") { session.screen = .search }
                    tile("bookmark", "Book-\nmarks") { session.library(.bookmarks) }
                    tile("book", "Bhagavad\nGita") { session.screen = .gita }
                    tile("books.vertical", "The\nLibrary") { session.library(.contents) }
                }
                Heading("The ten volumes", "Tap a volume to continue where you reached in it.")
                ForEach(Volume.all) { volume in
                    let reached = session.saved.furthest[volume.id]
                    Button { session.open(reached ?? volume.pages.lowerBound) } label: {
                        VolumeLeaf(volume: volume, reached: reached)
                    }
                }
                Text("LANDMARKS").font(.serif(19, .bold)).foregroundColor(p.gold)
                    .frame(maxWidth: .infinity, alignment: .leading)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack {
                        ForEach(Book.landmarks, id: \.1) { label, page in
                            Chip(title: "\(label) · p. \(page)") { session.open(page) }
                        }
                    }
                }
                Leaf {
                    Text("Three ways to read each page").font(.serif(19, .bold)).foregroundColor(p.accent)
                    Text("Original shows each page as printed, including paintings, trees and maps. Text fits the book’s words to your screen. Summary retells the page in one paragraph.").lineSpacing(4)
                    Text("The book and your reading history stay on this phone.").font(.serif(14)).foregroundColor(p.muted)
                }
            }.padding(.horizontal, 16).padding(.vertical, 12)
        }
    }

    private var continueCard: some View {
        let page = session.page
        return Leaf {
            HStack(spacing: 14) {
                if let thumbnail {
                    Image(uiImage: thumbnail).resizable().scaledToFit()
                        .frame(width: 60, height: 80).accessibilityHidden(true)
                }
                VStack(alignment: .leading, spacing: 5) {
                    Text("CONTINUE READING").tracking(0.6).font(.serif(13)).foregroundColor(p.secondary)
                    Text(book.summaries[page - 1].heading).font(.serif(21, .semibold)).lineLimit(2)
                    Text("\(session.volume.title) · PDF page \(String(page)) of 3723").font(.serif(15))
                    ProgressView(value: Double(page) / Double(Book.pages.count)).tint(p.accent)
                    Text("\(page * 100 / Book.pages.count)% through the whole book")
                        .font(.serif(14)).foregroundColor(p.muted)
                }
            }
            Button("Open the book") { session.screen = .read }
                .buttonStyle(PrimaryButton()).accessibilityIdentifier("open-book").padding(.top, 8)
        }
        .task(id: page) { thumbnail = try? await book.pdf.render(page, width: 240) }
    }

    private func tile(_ icon: String, _ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 9) {
                Image(systemName: icon).font(.system(size: 23)).foregroundColor(p.accent)
                Text(title).font(.serif(15, .semibold)).multilineTextAlignment(.center)
                    .lineLimit(2).minimumScaleFactor(0.72)
            }
            .padding(.horizontal, 3).frame(maxWidth: .infinity, minHeight: 104)
            .foregroundColor(p.ink).background(p.paper, in: RoundedRectangle(cornerRadius: 5))
            .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule))
        }.accessibilityLabel(title.replacingOccurrences(of: "-\n", with: "").replacingOccurrences(of: "\n", with: " "))
    }
}

struct VolumeLeaf: View {
    @Environment(\.palette) private var p
    let volume: Volume
    var reached: Int?
    var showContents = false

    var body: some View {
        Leaf {
            HStack {
                Text(volume.title).font(.serif(21, .bold)).foregroundColor(p.accent)
                Spacer()
                Text(volume.range).font(.serif(16, .semibold)).foregroundColor(p.secondary)
            }
            Text("\(volume.sections) · \(volume.pages.count) pages")
            if showContents {
                Text(volume.contents).font(.serif(15)).lineSpacing(3).foregroundColor(p.muted)
            } else if let reached {
                ProgressView(value: Double(reached - volume.pages.lowerBound + 1) / Double(volume.pages.count)).tint(p.accent)
                Text(reached == volume.pages.upperBound ? "Finished this volume" : "Reached PDF page \(reached) of this volume")
                    .font(.serif(14)).foregroundColor(p.muted)
            }
        }
    }
}

struct Settings: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    var body: some View {
        VStack(spacing: 8) {
            HStack {
                Text("SETTINGS").font(.serif(21, .bold)).foregroundColor(p.gold)
                Spacer()
                Button("Done") { session.settings = false }.frame(minHeight: 44)
            }
            ScrollView {
                VStack(spacing: 16) {
                    Leaf {
                        title("Appearance")
                        ForEach(Appearance.allCases, id: \.self) { option in
                            Button { session.saved.appearance = option } label: {
                                HStack {
                                    Image(systemName: session.saved.appearance == option ? "largecircle.fill.circle" : "circle")
                                        .foregroundColor(p.accent)
                                    Text(option.rawValue)
                                    Spacer()
                                }.frame(minHeight: 40).contentShape(Rectangle())
                            }.accessibilityLabel(option.rawValue)
                        }
                        Text("The original printed pages always keep their colours.").font(.serif(14)).foregroundColor(p.muted)
                    }
                    Leaf {
                        title("Reading")
                        Toggle("Keep the screen on while reading", isOn: $session.saved.keepAwake)
                        Toggle("Page-turn movement", isOn: $session.saved.animations)
                        Toggle("Prepare the next pages", isOn: $session.saved.prefetch)
                        Toggle("High-quality page pictures", isOn: $session.saved.highQuality)
                        Text("Text size for Text and Summary").font(.serif(16, .semibold)).padding(.top, 8)
                        Picker("Text size", selection: $session.saved.size) {
                            Text("Small").tag(0)
                            Text("Medium").tag(1)
                            Text("Large").tag(2)
                        }.pickerStyle(.segmented)
                    }.tint(p.accent)
                    Leaf {
                        title("About this book")
                        Text("The Mahabharata, translated by Bibek Debroy and published by Penguin Books, follows the Bhandarkar critical edition.")
                        Text("The ten volumes contain 3,723 pages. Each page has a summary. The 100 pages without a text layer are available in Original.")
                        Text("The ledger includes 483 people, 186 places, 347 timeline entries and the line from Soma to Janamejaya.")
                        Text("Version 1.0 for iPhone · Offline reading, no account or analytics.").font(.serif(14))
                    }.lineSpacing(4)
                }.padding(.bottom)
            }
        }
        .padding(.horizontal, 16).padding(.top, 12)
        .background(p.background.ignoresSafeArea()).foregroundColor(.cream)
        .font(.serif(17)).buttonStyle(.plain)
    }

    private func title(_ name: String) -> some View {
        Text(name).font(.serif(21, .bold)).foregroundColor(p.accent)
    }
}
