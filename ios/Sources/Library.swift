import SwiftUI

struct Library: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    let book: Book

    var body: some View {
        VStack(spacing: 12) {
            Heading("The library", "Contents of the ten volumes and the continuity ledger. Follow each reference to its PDF page.")
            ScrollViewReader { proxy in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(LibrarySection.allCases, id: \.self) { section in
                            Chip(title: section.rawValue, selected: section == session.section) {
                                session.section = section
                                withAnimation { proxy.scrollTo(section, anchor: .center) }
                            }.id(section)
                        }
                    }
                }.onAppear { proxy.scrollTo(session.section, anchor: .center) }
            }
            Group {
                switch session.section {
                case .contents: contents
                case .people: LedgerList(entries: book.ledger.characters, label: "people")
                case .places: LedgerList(entries: book.ledger.places, label: "places")
                case .timeline: LedgerList(entries: book.ledger.timeline, label: "events")
                case .family: family
                case .bookmarks: bookmarks
                }
            }.id(session.section).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }.padding(.horizontal, 16).padding(.top, 18)
    }

    private var contents: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                ForEach(Volume.all) { volume in
                    Button { session.open(volume.pages.lowerBound, mode: .original) } label: {
                        VolumeLeaf(volume: volume, showContents: true)
                    }
                }
                Leaf {
                    Text("Landmarks").font(.serif(21, .bold)).foregroundColor(p.accent)
                    ForEach(Book.landmarks, id: \.1) { label, page in
                        Button { session.open(page, mode: .original) } label: {
                            HStack {
                                Text(label)
                                Spacer()
                                Text("p. \(String(page))").foregroundColor(p.secondary).fixedSize()
                            }.frame(minHeight: 44).contentShape(Rectangle())
                        }
                    }
                }
            }.padding(.bottom)
        }
    }

    private var family: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(book.ledger.mainLineNote).italic().lineSpacing(5)
                Leaf {
                    ForEach(book.ledger.mainLine.indices, id: \.self) { i in
                        HStack(spacing: 12) {
                            Text(String(i + 1)).font(.serif(15, .bold)).foregroundColor(p.accent)
                                .frame(width: 30, height: 30).overlay(Circle().stroke(p.rule))
                            Text(book.ledger.mainLine[i]).font(.serif(21, .semibold))
                            if i < book.ledger.mainLine.count - 1 { Text("↓").foregroundColor(p.secondary) }
                        }
                    }
                }
                Text("Open the printed family trees in Original.")
                HStack {
                    ForEach(9...11, id: \.self) { page in
                        Chip(title: "Tree · p. \(page)") { session.open(page, mode: .original) }
                    }
                }
            }.padding(.bottom)
        }
    }

    private var bookmarks: some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                if session.saved.bookmarks.isEmpty {
                    Leaf {
                        Text("No bookmarks yet").font(.serif(21, .bold)).foregroundColor(p.accent)
                        Text("Tap the bookmark ribbon while reading to save a page here.")
                    }
                }
                ForEach(session.saved.bookmarks.sorted(), id: \.self) { page in
                    Leaf {
                        HStack {
                            Button { session.open(page, mode: .original) } label: {
                                VStack(alignment: .leading, spacing: 6) {
                                    Text(book.summaries[page - 1].heading).font(.serif(18, .semibold))
                                    Text("\(Volume.containing(page).title) · PDF page \(String(page))").foregroundColor(p.secondary)
                                }.frame(maxWidth: .infinity, alignment: .leading).contentShape(Rectangle())
                            }.accessibilityIdentifier("saved-\(page)")
                            Button { session.bookmark(page) } label: {
                                Image(systemName: "bookmark.fill").foregroundColor(p.accent).frame(width: 44, height: 44)
                            }.accessibilityLabel("Remove bookmark from page \(String(page))")
                        }
                    }
                }
            }.padding(.bottom)
        }
    }
}

private struct LedgerList: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    @State private var filter = ""
    let entries: [Ledger.Entry]
    let label: String

    var body: some View {
        let matches = entries.indices.filter {
            filter.isEmpty || entries[$0].name.localizedCaseInsensitiveContains(filter)
                || entries[$0].note.localizedCaseInsensitiveContains(filter)
        }
        VStack(alignment: .leading, spacing: 8) {
            SearchField(prompt: "Filter \(label)…", query: $filter)
            Text("\(matches.count) of \(entries.count) \(label)").font(.serif(14))
            ScrollView {
                LazyVStack(spacing: 10) {
                    ForEach(matches, id: \.self) { i in
                        let entry = entries[i]
                        Leaf {
                            HStack {
                                Text(entry.name).font(.serif(21, .bold)).foregroundColor(p.accent)
                                Spacer()
                                if let kind = entry.kind {
                                    Text(kind.uppercased()).font(.serif(12)).foregroundColor(p.secondary)
                                }
                            }
                            Text(entry.note).font(.serif(17)).lineSpacing(4)
                            ScrollView(.horizontal, showsIndicators: false) {
                                LazyHStack {
                                    ForEach(entry.on.indices, id: \.self) { j in
                                        let page = entry.on[j]
                                        Chip(title: "p. \(page)") { session.open(page, mode: .summary) }
                                    }
                                }.frame(height: 40)
                            }
                        }
                    }
                }.padding(.bottom)
            }.scrollDismissesKeyboard(.immediately).id(filter)
        }
    }
}
