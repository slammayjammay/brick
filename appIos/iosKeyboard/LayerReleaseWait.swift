import UIKit

// Calls [onDone] a few frames after [layer] is destroyed, or after a timeout.
// Calls [collectGarbage] every few frames while waiting. Does not hold
// [layer].
final class LayerReleaseWait {

    private let marginFrames = 4
    private let garbageEveryFrames = 6
    private let timeout: CFTimeInterval = 2

    private let collectGarbage: () -> Void
    private let onDone: () -> Void
    private let startTime = CACurrentMediaTime()
    private var displayLink: CADisplayLink?
    private var frames = 0
    private var released = false
    private var framesSinceRelease = 0

    private static var markerKey: UInt8 = 0

    init(layer: CALayer?, collectGarbage: @escaping () -> Void, onDone: @escaping () -> Void) {
        self.collectGarbage = collectGarbage
        self.onDone = onDone
        if let layer = layer {
            let marker = ReleaseMarker { [weak self] in
                DispatchQueue.main.async { self?.released = true }
            }
            objc_setAssociatedObject(layer, &LayerReleaseWait.markerKey, marker, .OBJC_ASSOCIATION_RETAIN)
        }
        let link = CADisplayLink(target: self, selector: #selector(onFrame))
        displayLink = link
        link.add(to: .main, forMode: .common)
    }

    func cancel() {
        displayLink?.invalidate()
        displayLink = nil
    }

    @objc private func onFrame() {
        frames += 1
        if released {
            framesSinceRelease += 1
            if framesSinceRelease >= marginFrames { finish() }
            return
        }
        if CACurrentMediaTime() - startTime >= timeout {
            finish()
            return
        }
        if frames % garbageEveryFrames == 0 { collectGarbage() }
    }

    private func finish() {
        cancel()
        onDone()
    }
}

// Runs [onRelease] when destroyed, which happens when the object it is
// attached to is destroyed.
private final class ReleaseMarker {

    private let onRelease: () -> Void

    init(onRelease: @escaping () -> Void) {
        self.onRelease = onRelease
    }

    deinit {
        onRelease()
    }
}
