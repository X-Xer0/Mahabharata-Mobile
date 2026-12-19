import SwiftUI

struct Search: View {
    private struct Request: Equatable {
        let term: String
        let scope: Scope
    }

    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    @State private var query = ""
    @State private var scope = Scope.original
    @State private var hits = [Hit]()
    @State private var finished: Request?
    let book: Book

    private var subtitle: String {
        switch scope {
        case .original: return "The book’s own words, across all 3,723 pages."
        case .summaries: return "A one-paragraph retelling of every page."
        case .ledger: return "People, places and events in the continuity ledger."
        }
    }

    var body: some View {
        let request = Request(term: query.trimmingCharacters(in: .whitespacesAndNewlines), scope: scope)
        VStack(alignment: .leading, spacing: 12) {
            Heading("Search the book", subtitle)
            SearchField(prompt: "A name, place or word…", query: $query)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Scope.allCases, id: \.self) { option in
                        Chip(title: option.rawValue, selected: scope == option) { scope = option }
                    }
                }
            }
            if request.term.count < 2 {
                Text("Type at least two letters. Try “Kurukshetra” or “Droupadi”.").lineSpacing(4)
            } else if finished != request {
                ProgressView("Searching…").tint(.cream)
            } else if hits.isEmpty {
                Text("No matches for “\(request.term)”. Try a shorter word or another spelling.")
            } else {
                Text(hits.count == 200 ? "First 200 matches" : "\(hits.count) matching \(scope == .ledger ? "entries" : "pages")")
                    .accessibilityIdentifier("match-count")
                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(hits.indices, id: \.self) { index in
                            let hit = hits[index]
                            Button {
                                session.open(hit.page, mode: scope == .original ? .text : .summary)
                            } label: {
                                Leaf {
                                    Text("PDF p. \(String(hit.page)) · \(hit.label)")
                                        .font(.serif(14, .semibold)).foregroundColor(p.secondary)
                                    Text(highlight(hit.snippet, term: request.term)).font(.serif(18)).lineSpacing(4)
                                }
                            }.accessibilityIdentifier("hit-\(index)")
                        }
                    }
                }
                .scrollDismissesKeyboard(.immediately)
                .id(request.term + scope.rawValue)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 16).padding(.top, 18)
        .task(id: request) {
            finished = nil
            guard request.term.count >= 2 else { return }
            do {
                try await Task.sleep(nanoseconds: 220_000_000)
                let results = try await book.search(request.term, in: request.scope)
                try Task.checkCancellation()
                hits = results
                finished = request
            } catch { /* A newer query or navigation cancelled the search. */ }
        }
    }

    private func highlight(_ snippet: String, term: String) -> AttributedString {
        var result = AttributedString(snippet)
        if let range = result.range(of: term, options: .caseInsensitive) {
            result[range].foregroundColor = p.accent
            result[range].font = .serif(18, .bold)
        }
        return result
    }
}
