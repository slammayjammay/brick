import UIKit
import Shared

class KeyboardViewController: UIInputViewController {

    private var keyboard: SystemKeyboard?
    private var compose: UIViewController?
    private var heightConstraint: NSLayoutConstraint?

    // Set while no Compose view is shown, until the old one's memory is freed.
    private var releaseWait: LayerReleaseWait?

    // The newest height asked for while [releaseWait] is set.
    private var pendingHeight: CGFloat?

    deinit {
        releaseWait?.cancel()
        keyboard?.dispose()
    }

    override func loadView() {
        view = UIView()
    }

    override func viewDidLoad() {
        super.viewDidLoad()

        let keyboard = SystemKeyboard(
            onHeightChanged: { [weak self] height in
                self?.applyHeight(CGFloat(height.doubleValue))
            }
        )
        self.keyboard = keyboard
        showCompose()

        heightConstraint = view.heightAnchor.constraint(equalToConstant: UIScreen.main.bounds.height * 0.5)
        heightConstraint?.isActive = true
    }


    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        keyboard?.attach(controller: self)
        keyboard?.onStartInputView()
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        keyboard?.onFinishInputView()
        // The keyboard holds this controller while attached, and this holds
        // the keyboard, so detach here or neither would ever be freed.
        // viewWillAppear attaches again if the keyboard comes back.
        keyboard?.detach()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        keyboard?.onLayout()
    }

    private func applyHeight(_ height: CGFloat) {
        DispatchQueue.main.async { [weak self] in
            self?.resize(to: height)
        }
    }

    // While on screen, the Compose view is removed and a new one is shown at
    // the new height once the old one's drawing layer is freed.
    private func resize(to height: CGFloat) {
        if releaseWait != nil {
            pendingHeight = height
            return
        }
        guard let heightConstraint = heightConstraint, heightConstraint.constant != height else { return }
        guard view.window != nil, let compose = compose else {
            heightConstraint.constant = height
            return
        }
        pendingHeight = height
        let layer = drawingLayer(in: compose.view.layer)
        removeCompose()
        releaseWait = LayerReleaseWait(
            layer: layer,
            collectGarbage: { [weak self] in self?.keyboard?.collectGarbage() },
            onDone: { [weak self] in self?.finishResize() }
        )
    }

    private func finishResize() {
        releaseWait = nil
        if let height = pendingHeight {
            heightConstraint?.constant = height
        }
        pendingHeight = nil
        showCompose()
    }

    private func showCompose() {
        guard let keyboard = keyboard else { return }
        let compose = keyboard.makeViewController()
        addChild(compose)
        compose.view.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(compose.view)
        NSLayoutConstraint.activate([
            compose.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            compose.view.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            compose.view.topAnchor.constraint(equalTo: view.topAnchor),
            compose.view.bottomAnchor.constraint(equalTo: view.bottomAnchor),
        ])
        compose.didMove(toParent: self)
        self.compose = compose
    }

    private func removeCompose() {
        guard let compose = compose else { return }
        compose.willMove(toParent: nil)
        compose.view.removeFromSuperview()
        compose.removeFromParent()
        self.compose = nil
    }

    // Taken as the layer Compose draws into: the largest layer with no layers
    // inside it.
    private func drawingLayer(in root: CALayer) -> CALayer? {
        var best: CALayer?
        var bestArea: CGFloat = -1
        var stack = [root]
        while let layer = stack.popLast() {
            let sublayers = layer.sublayers ?? []
            if sublayers.isEmpty {
                let area = layer.bounds.width * layer.bounds.height
                if area > bestArea {
                    best = layer
                    bestArea = area
                }
            } else {
                stack.append(contentsOf: sublayers)
            }
        }
        return best
    }
}
