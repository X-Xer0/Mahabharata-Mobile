import SwiftUI

struct Reader: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var showJump = false
    @State private var scrub: Int?
    let book: Book

    var body: some View {
        VStack(spacing: 0) {
            toolbar
            HStack(spacing: 0) {
                ForEach(Mode.allCases, id: \.self) { mode in
                    let active = session.saved.mode == mode
                    Button {
                        session.saved.mode = mode
                    } label: {
                        Text(mode.rawValue).font(.serif(16, .semibold))
                            .frame(maxWidth: .infinity, minHeight: 40)
                            .foregroundColor(active ? p.contrast : .cream)
                            .background(active ? p.accent : Color.clear)
                            .contentShape(Rectangle())
                    }
                    .accessibilityIdentifier("mode-" + mode.rawValue)
                    .accessibilityAddTraits(active ? .isSelected : [])
                }
            }
            .background(p.panel.opacity(0.25))
            .clipShape(RoundedRectangle(cornerRadius: 6))
            .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(p.rule))
            .padding(.horizontal, 16).padding(.bottom, 4)

            Group {
                switch session.saved.mode {
                case .original:
                    PrintedPage(pdf: book.pdf, page: session.page)
                case .text:
                    textPage
                case .summary:
                    summaryPage
                }
            }
            .id(session.page)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .transition(.asymmetric(insertion: .offset(x: 42).combined(with: .opacity), removal: .opacity))
            .animation(session.saved.animations && !reduceMotion ? .easeOut(duration: 0.22) : nil, value: session.page)
            .clipped()
            controls
        }
        .sheet(isPresented: $showJump) {
            JumpSheet()
                .environment(\.palette, p)
                .presentationDragIndicator(.visible)
        }
    }

    private var toolbar: some View {
        let marked = session.saved.bookmarks.contains(session.page)
        return HStack(spacing: 0) {
            Button { session.screen = .home } label: {
                Image(systemName: "chevron.left").frame(width: 44, height: 50)
            }.accessibilityLabel("Back to home")
            VStack(spacing: 2) {
                Text("\(session.volume.title) · \(session.volume.sections)").font(.serif(17, .semibold))
                    .lineLimit(1).minimumScaleFactor(0.65)
                Text("PDF page \(String(session.page)) of 3723").font(.serif(14)).opacity(0.85)
            }.frame(maxWidth: .infinity)
            Button { session.bookmark(session.page) } label: {
                Image(systemName: marked ? "bookmark.fill" : "bookmark")
                    .foregroundColor(marked ? p.gold : .cream).frame(width: 44, height: 50)
            }
            .accessibilityLabel(marked ? "Remove bookmark" : "Bookmark")
            .accessibilityIdentifier("bookmark")
            Button { session.settings = true } label: {
                Image(systemName: "gearshape").frame(width: 44, height: 50)
            }.accessibilityLabel("Settings")
        }.font(.system(size: 20)).padding(.horizontal, 4).padding(.bottom, 3)
    }

    private var controls: some View {
        VStack(spacing: 3) {
            p.rule.frame(height: 1).opacity(0.6)
            if let scrub {
                Text("PDF page \(String(scrub)) — \(Volume.containing(scrub).title)")
            } else {
                Text("\(session.volume.title) · \(session.volume.storyLabel)")
            }
            PageSlider(value: scrub ?? session.page, preview: { scrub = $0 }) { page in
                session.open(page)
                scrub = nil
            }.padding(.horizontal, 16)
            HStack(spacing: 4) {
                Button("← Previous") { session.turn(-1) }
                    .disabled(session.page == 1).frame(maxWidth: .infinity, minHeight: 44)
                Button { showJump = true } label: {
                    Text("Page \(String(session.page))")
                        .padding(.horizontal, 14).frame(minHeight: 44)
                        .background(p.panel, in: RoundedRectangle(cornerRadius: 6)).foregroundColor(p.ink)
                }.accessibilityIdentifier("jump")
                Button("Next →") { session.turn(1) }
                    .disabled(session.page == Book.pages.upperBound).frame(maxWidth: .infinity, minHeight: 44)
            }
            .font(.serif(17, .semibold)).lineLimit(1).minimumScaleFactor(0.75)
        }.font(.serif(14)).padding(.bottom, 6)
    }

    private var textPage: some View {
        let text = book.text[session.page - 1]
        let size: CGFloat = [16, 19, 22][session.saved.size]
        return ScrollView {
            if text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                VStack(spacing: 18) {
                    Lotus()
                    Text("No text layer on this page").font(.serif(22, .bold)).foregroundColor(p.accent)
                    Text("This printed page contains an illustration, map, family tree or blank space. Open Original to view it as printed.")
                        .font(.serif(18)).lineSpacing(5)
                    Button("See the original page") { session.saved.mode = .original }.buttonStyle(PrimaryButton())
                }.multilineTextAlignment(.center).padding(24)
            } else {
                Text(text).font(.serif(size)).lineSpacing(size * 0.36).textSelection(.enabled)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 22).padding(.vertical, 18)
                    .accessibilityIdentifier("text-\(session.page)")
            }
        }.frame(maxWidth: .infinity).background(p.paper).foregroundColor(p.ink)
    }

    private var summaryPage: some View {
        let summary = book.summaries[session.page - 1]
        let size: CGFloat = [17, 20, 23][session.saved.size]
        let kind = summary.kind.replacingOccurrences(of: "-", with: " ").capitalized
        return ScrollView {
            VStack(spacing: 12) {
                Lotus()
                Text(summary.heading).font(.serif(23, .bold)).foregroundColor(p.accent)
                    .multilineTextAlignment(.center).accessibilityIdentifier("summary-\(session.page)")
                Text("\(session.volume.title) · PDF page \(String(session.page)) · \(kind)")
                    .font(.serif(14)).foregroundColor(p.muted)
                p.rule.frame(width: 120, height: 1)
                Text(summary.text).font(.serif(size)).lineSpacing(size * 0.36).textSelection(.enabled)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button("Open the original page") { session.saved.mode = .original }
                    .buttonStyle(PrimaryButton()).padding(.top)
            }.padding(20)
        }
        .foregroundColor(p.ink).background(p.paper)
        .clipShape(RoundedRectangle(cornerRadius: 5))
        .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(p.rule))
        .padding(12)
    }
}

private struct PageSlider: View {
    let value: Int
    let preview: (Int) -> Void
    let commit: (Int) -> Void
    @State private var dragged: Int?

    var body: some View {
        Slider(value: Binding(get: { Double(dragged ?? value) }, set: { raw in
            let next = Int(raw.rounded())
            dragged = next
            preview(next)
        }), in: 1...Double(Book.pages.upperBound), step: 1, onEditingChanged: { editing in
            if !editing, let dragged {
                commit(dragged)
                self.dragged = nil
            }
        })
        .accessibilityLabel("PDF page")
        .accessibilityValue(String(value))
        .accessibilityAdjustableAction { direction in
            let page = value + (direction == .increment ? 1 : -1)
            if Book.pages.contains(page) { commit(page) }
        }
    }
}

private struct JumpSheet: View {
    @EnvironmentObject private var session: Session
    @Environment(\.palette) private var p
    @Environment(\.dismiss) private var dismiss
    @State private var number = ""
    @State private var scrub: Int?
    private var target: Int? { Int(number).flatMap { Book.pages.contains($0) ? $0 : nil } }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    Text("Go to PDF page").font(.serif(23, .bold)).foregroundColor(p.accent)
                    Spacer()
                    Button("Cancel") { dismiss() }.frame(minHeight: 44)
                }
                Text("Enter a page from 1 to 3723.")
                HStack {
                    TextField("PDF page", text: $number)
                        .keyboardType(.numberPad).textFieldStyle(.plain)
                        .padding(13).overlay(RoundedRectangle(cornerRadius: 5).stroke(p.rule))
                        .accessibilityIdentifier("page-number")
                    Button("Go") { if let target { go(target) } }
                        .buttonStyle(PrimaryButton()).frame(width: 78)
                        .disabled(target == nil).opacity(target == nil ? 0.5 : 1)
                }
                if !number.isEmpty && target == nil {
                    Text("Choose a page between 1 and 3723.").foregroundColor(p.accent)
                }
                Text("Or slide to PDF page \(String(scrub ?? session.page))")
                PageSlider(value: scrub ?? session.page, preview: { scrub = $0 }, commit: go)
                Text("Volumes").font(.serif(20, .bold)).foregroundColor(p.accent)
                ForEach(Volume.all) { volume in
                    row(volume.title, volume.range, volume.pages.lowerBound)
                }
                Text("Landmarks").font(.serif(20, .bold)).foregroundColor(p.accent)
                ForEach(Book.landmarks, id: \.1) { label, page in row(label, "p. \(page)", page) }
            }.padding(22)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(p.paper.ignoresSafeArea()).foregroundColor(p.ink)
        .tint(p.accent).buttonStyle(.plain).font(.serif(17))
    }

    private func row(_ label: String, _ detail: String, _ page: Int) -> some View {
        Button { go(page) } label: {
            HStack {
                Text(label)
                Spacer()
                Text(detail).foregroundColor(p.secondary)
            }.frame(minHeight: 40).contentShape(Rectangle())
        }
    }

    private func go(_ page: Int) {
        session.open(page)
        dismiss()
    }
}
