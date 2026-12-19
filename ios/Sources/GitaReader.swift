import SwiftUI

struct GitaReader: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    let chapters: [Gita.Chapter]
    private var index: Int { session.saved.chapter }
    private var chapter: Gita.Chapter { chapters[index] }
    private var hindi: Bool { session.saved.hindi }

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            Text("Bhagavad Gita").font(.serif(28, .bold)).foregroundColor(p.gold)
            Text("Chapter \(chapter.n) · \(hindi ? chapter.hi : chapter.en)").font(.serif(17)).italic()
            Button { session.open(Book.gitaStart, mode: .original) } label: {
                Text("Section 63 · Volume 5 · PDF pages 1247–1279  →")
                    .font(.serif(15)).underline().foregroundColor(p.gold)
            }.accessibilityIdentifier("printed-gita")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 7) {
                    Chip(title: "English", selected: !hindi) { session.saved.hindi = false }
                    Chip(title: "हिन्दी", selected: hindi) { session.saved.hindi = true }
                    Button { session.saved.transliteration.toggle() } label: {
                        Label("Transliteration", systemImage: session.saved.transliteration ? "checkmark.square.fill" : "square")
                    }.padding(.leading, 5)
                }
            }
            ScrollViewReader { proxy in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(chapters.indices, id: \.self) { i in
                            Chip(title: String(chapters[i].n), selected: i == index) { session.saved.chapter = i }
                                .accessibilityLabel("Chapter \(i + 1)").id(i)
                        }
                    }
                }
                .onAppear { proxy.scrollTo(index, anchor: .center) }
                .onChange(of: index) { newValue in
                    withAnimation { proxy.scrollTo(newValue, anchor: .center) }
                }
            }
            verses.id(index)
            HStack {
                Button("← Previous chapter") { session.saved.chapter -= 1 }.disabled(index == 0)
                Spacer()
                Button("Next chapter →") { session.saved.chapter += 1 }.disabled(index == chapters.count - 1)
            }.font(.serif(16, .semibold)).lineLimit(1).minimumScaleFactor(0.75).frame(minHeight: 44)
        }.padding(.top, 14).padding(.horizontal, 16)
    }

    private var verses: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 16) {
                VStack(spacing: 6) {
                    Text(chapter.sa).font(.serif(22, .bold)).foregroundColor(p.accent)
                    Text(hindi ? chapter.hi : chapter.en).italic()
                    Text("\(chapter.verses.count) verses").font(.serif(14)).foregroundColor(p.muted)
                }.multilineTextAlignment(.center).frame(maxWidth: .infinity)
                ForEach(chapter.verses, id: \.n) { verse in
                    VStack(alignment: .leading, spacing: 7) {
                        let speaker = verse.speaker.isEmpty ? "" : " · " + verse.speaker.uppercased()
                        Text("VERSE \(chapter.n).\(verse.n)\(speaker)").font(.serif(15, .bold)).foregroundColor(p.accent)
                            .accessibilityIdentifier("verse-\(chapter.n)-\(verse.n)")
                        Text(verse.sa).font(.serif(20)).lineSpacing(7)
                        if session.saved.transliteration && !verse.transliteration.isEmpty {
                            Text(verse.transliteration).italic().lineSpacing(5).foregroundColor(p.muted)
                        }
                        Text(hindi ? verse.hi : verse.en).font(.serif(18)).lineSpacing(6)
                        p.rule.opacity(0.5).frame(height: 1).padding(.top, 5)
                    }.textSelection(.enabled)
                }
                Text("Traditional Sanskrit text from deepakrakshit/bhagavad-gita-dataset (MIT), cross-checked against vedicscriptures/bhagavad-gita-data.")
                    .font(.serif(14)).foregroundColor(p.muted)
                Button("Read the printed Gita (PDF 1247)") { session.open(Book.gitaStart, mode: .original) }
                    .buttonStyle(PrimaryButton())
            }.padding(18)
        }
        .foregroundColor(p.ink).background(p.paper)
        .clipShape(RoundedRectangle(cornerRadius: 5))
        .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule))
    }
}
