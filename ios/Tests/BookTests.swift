import XCTest
import UIKit
@testable import Mahabharata

final class BookTests: XCTestCase {
    func testVolumeMap() {
        XCTAssertEqual(Volume.all.flatMap(\.pages), Array(Book.pages))
        for volume in Volume.all {
            for number in volume.pages {
                XCTAssertEqual(Volume.containing(number).id, volume.id)
            }
        }
    }

    func testBundledReader() async throws {
        let book = try await Book.load()
        XCTAssertEqual(book.summaries.count, 3723)
        XCTAssertEqual(book.text.count, 3723)
        XCTAssertEqual(book.text.filter { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }.count, 100)
        XCTAssertTrue(book.text[1246].contains("Bhagavad Gita Parva"))
        XCTAssertTrue(book.summaries[1246].heading.contains("Bhagavad Gita"))
        XCTAssertEqual(book.chapters.map(\.n), Array(1...18))
        XCTAssertEqual(book.chapters.flatMap(\.verses).count, 700)
        let ledger = book.ledger
        XCTAssertEqual(ledger.characters.count, 483)
        XCTAssertEqual(ledger.places.count, 186)
        XCTAssertEqual(ledger.timeline.count, 347)
        XCTAssertEqual(ledger.mainLine.count, 13)
        for entry in ledger.characters + ledger.places + ledger.timeline {
            XCTAssertFalse(entry.on.isEmpty)
            XCTAssertTrue(entry.on.allSatisfy(Book.pages.contains))
        }
        for page in [1, 9, 13, 1247, 1248, 3723] {
            let image = try await book.pdf.render(page, width: 640)
            XCTAssertEqual(image.cgImage?.width, 640)
            XCTAssertGreaterThan(image.size.height, 0)
        }
        // A full-bleed cover must fill the raster even on a 3x display.
        let cover = try await book.pdf.render(1, width: 1206)
        let image = try XCTUnwrap(cover.cgImage)
        let corner = try XCTUnwrap(image.cropping(to: CGRect(x: 20, y: 20, width: 40, height: 40)))
        let sample = try XCTUnwrap(CGContext(data: nil, width: 1, height: 1, bitsPerComponent: 8,
                                             bytesPerRow: 1, space: CGColorSpaceCreateDeviceGray(),
                                             bitmapInfo: CGImageAlphaInfo.none.rawValue))
        sample.draw(corner, in: CGRect(x: 0, y: 0, width: 1, height: 1))
        let value = try XCTUnwrap(sample.data).load(as: UInt8.self)
        XCTAssertLessThan(value, 245, "The printed cover has an unexpected white border")

        let hits = try await book.search("  KURUKSHETRA ", in: .original)
        XCTAssertEqual(hits.count, 136)
        XCTAssertEqual(hits.first?.page, 15)
        let common = try await book.search("Droupadi", in: .original)
        XCTAssertEqual(common.count, 200)
        let summaries = try await book.search("Bhagavad Gita", in: .summaries)
        XCTAssertTrue(summaries.contains { $0.page == 1247 })
        let people = try await book.search("Takshaka", in: .ledger)
        XCTAssertTrue(people.contains { $0.page == 44 && $0.label == "Person" })
    }

    @MainActor func testReadingHistory() throws {
        let name = UUID().uuidString
        let defaults = try XCTUnwrap(UserDefaults(suiteName: name))
        defer { defaults.removePersistentDomain(forName: name) }
        let session = Session(defaults: defaults)
        session.turn(-1)
        XCTAssertEqual(session.page, 1)
        session.open(276)
        session.turn(1)
        XCTAssertEqual(session.volume.id, 2)
        session.open(3723)
        session.turn(1)
        XCTAssertEqual(session.page, 3723)
        session.open(1247, mode: .summary)
        session.bookmark(1247)
        session.saved.appearance = .lamp
        session.turn(-1)
        let restored = Session(defaults: defaults)
        XCTAssertEqual(restored.page, 1246)
        XCTAssertEqual(restored.saved.furthest[5], 1247)
        XCTAssertEqual(restored.saved.mode, .summary)
        XCTAssertEqual(restored.saved.appearance, .lamp)
        XCTAssertTrue(restored.saved.bookmarks.contains(1247))
        restored.bookmark(1247)
        XCTAssertTrue(Session(defaults: defaults).saved.bookmarks.isEmpty)
    }
}
