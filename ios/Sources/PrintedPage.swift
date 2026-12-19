import SwiftUI
import UIKit

// CGPDFDocument is accessed serially, away from the main actor. Keep only a
// small number of recent bitmaps and let the OS evict them under pressure.
actor PrintedBook {
    private let document: CGPDFDocument
    private let cache = NSCache<NSString, UIImage>()

    init(url: URL) throws {
        guard let pdf = CGPDFDocument(url as CFURL), pdf.numberOfPages == Book.pages.count else {
            throw CocoaError(.fileReadCorruptFile)
        }
        document = pdf
        cache.totalCostLimit = 48 * 1024 * 1024
        cache.countLimit = 6
    }

    func render(_ number: Int, width: Int) throws -> UIImage {
        try Task.checkCancellation()
        let key = "\(number)-\(width)" as NSString
        if let image = cache.object(forKey: key) { return image }
        guard let page = document.page(at: number), width > 0 else { throw CocoaError(.fileReadCorruptFile) }
        let box = page.getBoxRect(.cropBox)
        // The verified edition has 3,723 unrotated pages. Map the full crop
        // box to the requested pixels, including when rendering above 72 dpi.
        let aspect = box.height / box.width
        let size = CGSize(width: CGFloat(width), height: ceil(CGFloat(width) * aspect))
        let format = UIGraphicsImageRendererFormat()
        format.opaque = true
        format.scale = 1
        let image = UIGraphicsImageRenderer(size: size, format: format).image { drawing in
            let bounds = CGRect(origin: .zero, size: size)
            UIColor.white.setFill()
            drawing.fill(bounds)
            let context = drawing.cgContext
            context.translateBy(x: 0, y: size.height)
            context.scaleBy(x: size.width / box.width, y: -size.height / box.height)
            context.translateBy(x: -box.minX, y: -box.minY)
            context.drawPDFPage(page)
        }
        cache.setObject(image, forKey: key, cost: Int(size.width * size.height * 4))
        return image
    }
}

struct PrintedPage: View {
    @EnvironmentObject private var session: Session
    @Environment(\.displayScale) private var scale
    let pdf: PrintedBook
    let page: Int
    @State private var bitmap: UIImage?
    @State private var zoom: CGFloat = 1
    @State private var failed = false

    var body: some View {
        GeometryReader { geometry in
            let factor: CGFloat = session.saved.highQuality ? 1.5 : 1
            let pixels = min(2800, Int(ceil(geometry.size.width * scale * factor * zoom)))
            ZStack {
                if let bitmap {
                    PageCanvas(image: bitmap, page: page, zoom: $zoom) { delta in
                        session.turn(delta)
                    }
                } else if failed {
                    Text("Could not open printed page \(String(page)).")
                } else {
                    ProgressView().tint(.cream)
                }
            }
            .frame(width: geometry.size.width, height: geometry.size.height)
            .task(id: pixels) {
                guard pixels > 0 else { return }
                do {
                    let rendered = try await pdf.render(page, width: pixels)
                    try Task.checkCancellation()
                    bitmap = rendered
                    if session.saved.prefetch && zoom == 1 {
                        try await Task.sleep(nanoseconds: 150_000_000)
                        for neighbor in [page + 1, page - 1] where Book.pages.contains(neighbor) {
                            _ = try? await pdf.render(neighbor, width: pixels)
                        }
                    }
                } catch is CancellationError {
                    return
                } catch {
                    failed = true
                }
            }
        }
    }
}

private struct PageCanvas: UIViewRepresentable {
    let image: UIImage
    let page: Int
    @Binding var zoom: CGFloat
    let turn: (Int) -> Void

    func makeUIView(context: Context) -> ZoomView {
        let view = ZoomView()
        view.onTurn = turn
        view.onZoom = { zoom = $0 }
        view.picture.accessibilityIdentifier = "printed-\(page)"
        view.picture.accessibilityValue = "100%"
        view.picture.accessibilityLabel = "Original printed page \(page)"
        view.picture.accessibilityHint = "Swipe or tap the edges to turn the page. Pinch or double-tap to zoom."
        return view
    }

    func updateUIView(_ view: ZoomView, context: Context) {
        view.picture.image = image
        view.setNeedsLayout()
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: ZoomView, context: Context) -> CGSize? {
        proposal.replacingUnspecifiedDimensions()
    }
}

private final class ZoomView: UIScrollView, UIScrollViewDelegate {
    let picture = UIImageView()
    var onTurn: ((Int) -> Void)?
    var onZoom: ((CGFloat) -> Void)?
    private var lastSize = CGSize.zero

    init() {
        super.init(frame: .zero)
        delegate = self
        maximumZoomScale = 5
        showsVerticalScrollIndicator = false
        showsHorizontalScrollIndicator = false
        contentInsetAdjustmentBehavior = .never
        picture.isAccessibilityElement = true
        picture.accessibilityTraits = .image
        picture.contentMode = .scaleAspectFit
        addSubview(picture)

        let single = UITapGestureRecognizer(target: self, action: #selector(edge(_:)))
        let double = UITapGestureRecognizer(target: self, action: #selector(magnify(_:)))
        double.numberOfTapsRequired = 2
        single.require(toFail: double)
        addGestureRecognizer(single)
        addGestureRecognizer(double)
        for direction in [UISwipeGestureRecognizer.Direction.left, .right] {
            let swipe = UISwipeGestureRecognizer(target: self, action: #selector(swipe(_:)))
            swipe.direction = direction
            addGestureRecognizer(swipe)
        }
    }

    required init?(coder: NSCoder) { nil }

    override func layoutSubviews() {
        super.layoutSubviews()
        guard bounds.size != lastSize, bounds.width > 0, let size = picture.image?.size else { return }
        lastSize = bounds.size
        setZoomScale(1, animated: false)
        let fit = min(bounds.width / size.width, bounds.height / size.height)
        picture.frame = CGRect(x: 0, y: 0, width: size.width * fit, height: size.height * fit)
        contentSize = picture.frame.size
        centerPage()
    }

    private func centerPage() {
        let x = max(0, (bounds.width - contentSize.width) / 2)
        let y = max(0, (bounds.height - contentSize.height) / 2)
        contentInset = UIEdgeInsets(top: y, left: x, bottom: y, right: x)
    }

    func viewForZooming(in scrollView: UIScrollView) -> UIView? { picture }
    func scrollViewDidZoom(_ scrollView: UIScrollView) { centerPage() }
    func scrollViewDidEndZooming(_ scrollView: UIScrollView, with view: UIView?, atScale scale: CGFloat) {
        picture.accessibilityValue = "\(Int((scale * 100).rounded()))%"
        onZoom?(scale)
    }

    @objc private func swipe(_ gesture: UISwipeGestureRecognizer) {
        if zoomScale <= 1.01 { onTurn?(gesture.direction == .left ? 1 : -1) }
    }

    @objc private func edge(_ gesture: UITapGestureRecognizer) {
        guard zoomScale <= 1.01 else { return }
        let x = (gesture.location(in: self).x - bounds.minX) / bounds.width
        if x < 0.25 { onTurn?(-1) }
        if x > 0.75 { onTurn?(1) }
    }

    @objc private func magnify(_ gesture: UITapGestureRecognizer) {
        if zoomScale > 1.01 {
            setZoomScale(1, animated: true)
        } else {
            let point = gesture.location(in: picture)
            let w = bounds.width / 2.5
            let h = bounds.height / 2.5
            zoom(to: CGRect(x: point.x - w / 2, y: point.y - h / 2, width: w, height: h), animated: true)
        }
    }
}
