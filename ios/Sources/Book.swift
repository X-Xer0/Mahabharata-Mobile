import Foundation

struct Volume: Identifiable {
    let id: Int
    let pages: ClosedRange<Int>
    let story: ClosedRange<Int>
    let sections: String

    init(_ id: Int, _ pages: ClosedRange<Int>, _ story: ClosedRange<Int>, _ sections: String) {
        self.id = id
        self.pages = pages
        self.story = story
        self.sections = "Sections " + sections
    }

    var title: String { "Volume \(id)" }
    var range: String { "\(pages.lowerBound)–\(pages.upperBound)" }
    var storyLabel: String { "Story \(story.lowerBound)–\(story.upperBound)" }
    var contents: String {
        "Front matter \(pages.lowerBound)–\(story.lowerBound - 1)\n\(storyLabel)\nBack matter \(story.upperBound + 1)–\(pages.upperBound)"
    }

    static let all = [
        Volume(1, 1...276, 21...226, "1–15"),
        Volume(2, 277...551, 301...488, "16–32"),
        Volume(3, 552...882, 576...815, "33–44"),
        Volume(4, 883...1185, 907...1132, "45–59"),
        Volume(5, 1186...1496, 1208...1435, "60–66"),
        Volume(6, 1497...1767, 1522...1725, "67–72"),
        Volume(7, 1768...2253, 1800...2109, "73–77"),
        Volume(8, 2254...2988, 2286...2739, "78–86 (part)"),
        Volume(9, 2989...3356, 3018...3288, "86–87 (part)"),
        Volume(10, 3357...3723, 3386...3670, "87–95")
    ]

    static func containing(_ page: Int) -> Volume {
        all.first { $0.pages.contains(page) }!
    }
}

struct Summary: Decodable {
    let heading, kind, text: String

    init(from decoder: Decoder) throws {
        var fields = try decoder.unkeyedContainer()
        heading = try fields.decode(String.self)
        kind = try fields.decode(String.self)
        text = try fields.decode(String.self)
    }
}

struct Ledger: Decodable {
    struct Entry: Decodable {
        let name, note: String
        let kind: String?
        let on: [Int]

        // The timeline uses label/detail where people and places use name/note.
        enum Key: String, CodingKey { case name, note, label, detail, kind, on }
        init(from decoder: Decoder) throws {
            let c = try decoder.container(keyedBy: Key.self)
            name = try c.decode(String.self, forKey: c.contains(.name) ? .name : .label)
            note = try c.decode(String.self, forKey: c.contains(.note) ? .note : .detail)
            kind = try c.decodeIfPresent(String.self, forKey: .kind)
            on = try c.decode([Int].self, forKey: .on)
        }
    }

    let characters, places, timeline: [Entry]
    let mainLine: [String]
    let mainLineNote: String
}

struct Gita: Decodable {
    struct Chapter: Decodable {
        let n: Int
        let sa, en, hi: String
        let verses: [Verse]
    }

    struct Verse: Decodable {
        let n: Int
        let speaker, sa, transliteration, en, hi: String

        init(from decoder: Decoder) throws {
            var fields = try decoder.unkeyedContainer()
            n = try fields.decode(Int.self)
            speaker = try fields.decode(String.self)
            sa = try fields.decode(String.self)
            transliteration = try fields.decode(String.self)
            en = try fields.decode(String.self)
            hi = try fields.decode(String.self)
        }
    }

    let chapters: [Chapter]
}

enum Scope: String, CaseIterable {
    case original = "Original words", summaries = "Summaries", ledger = "People & places"
}

struct Hit {
    let page: Int
    let label: String
    let snippet: String
}

struct Book {
    static let pages = 1...3723
    static let gitaStart = 1247
    static let landmarks = [
        ("Cover", 1), ("Family trees", 9), ("Map of the epic", 13),
        ("Bhagavad Gita begins (Section 63)", gitaStart),
        ("The war ends (Volume 7 story ends)", 2109),
        ("The Mahabharata ends (Svargarohana)", 3670), ("Final page (imprint)", 3723)
    ]

    let pdf: PrintedBook
    let text: [String]
    let summaries: [Summary]
    let ledger: Ledger
    let chapters: [Gita.Chapter]

    static func load() async throws -> Book {
        let folder = Bundle.main.bundleURL.appendingPathComponent("Book")
        func decode<T: Decodable>(_ file: String) throws -> T {
            let data = try Data(contentsOf: folder.appendingPathComponent(file))
            return try JSONDecoder().decode(T.self, from: data)
        }
        let pdf = try PrintedBook(url: folder.appendingPathComponent("mahabharata.pdf"))
        let raw = try String(contentsOf: folder.appendingPathComponent("pages.txt"), encoding: .utf8)
        let text = raw.components(separatedBy: "\u{c}") // Keep blank and illustrated pages.
        let summaries: [Summary] = try decode("summaries.json")
        let ledger: Ledger = try decode("ledger.json")
        let gita: Gita = try decode("gita.json")
        guard text.count == pages.count, summaries.count == pages.count,
              gita.chapters.count == 18 else { throw CocoaError(.fileReadCorruptFile) }
        return Book(pdf: pdf, text: text, summaries: summaries, ledger: ledger, chapters: gita.chapters)
    }

    // Nonisolated async work stays off the UI thread. A new query cancels the previous scan.
    func search(_ query: String, in scope: Scope) async throws -> [Hit] {
        let term = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard term.count >= 2 else { return [] }
        var hits: [Hit] = []
        func check(_ source: String, page: Int, label: String) {
            guard let range = source.range(of: term, options: .caseInsensitive) else { return }
            let start = source.index(range.lowerBound, offsetBy: -60, limitedBy: source.startIndex) ?? source.startIndex
            let end = source.index(range.upperBound, offsetBy: 110, limitedBy: source.endIndex) ?? source.endIndex
            let excerpt = source[start..<end].split(whereSeparator: \.isWhitespace).joined(separator: " ")
            let snippet = (start == source.startIndex ? "" : "…") + excerpt + (end == source.endIndex ? "" : "…")
            hits.append(Hit(page: page, label: label, snippet: snippet))
        }
        if scope == .ledger {
            for (entries, label) in [(ledger.characters, "Person"), (ledger.places, "Place"), (ledger.timeline, "Timeline")] {
                for entry in entries {
                    try Task.checkCancellation()
                    if let page = entry.on.first {
                        check(entry.name + " — " + entry.note, page: page, label: label)
                    }
                }
            }
            return Array(hits.sorted { $0.page < $1.page }.prefix(200))
        }
        for page in Self.pages {
            try Task.checkCancellation()
            if scope == .original {
                check(text[page - 1], page: page, label: "Original text")
            } else {
                let summary = summaries[page - 1]
                check(summary.heading + " " + summary.text, page: page, label: summary.heading)
            }
            if hits.count == 200 { break }
        }
        return hits
    }
}
