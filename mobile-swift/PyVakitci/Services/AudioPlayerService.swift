import Foundation
import AVFoundation

public class AudioPlayerService: NSObject, ObservableObject, AVAudioPlayerDelegate {
    public static let shared = AudioPlayerService()
    private var audioPlayer: AVAudioPlayer?

    @Published public var currentlyPlaying: String? = nil
    @Published public private(set) var isScheduledPlayback: Bool = false

    override public init() {
        super.init()
        setupAudioSession()
    }

    private func setupAudioSession() {
        do {
            try AVAudioSession.sharedInstance().setCategory(.playback, mode: .default, options: [])
            try AVAudioSession.sharedInstance().setActive(true)
        } catch {
            print("Audio session error: \(error)")
        }
    }

    public static func getSoundFileForPrayer(prayerName: String) -> String {
        let normalized = prayerName.lowercased()
            .replacingOccurrences(of: "ı", with: "i")
            .replacingOccurrences(of: "ö", with: "o")
            .replacingOccurrences(of: "ü", with: "u")
            .replacingOccurrences(of: "ş", with: "s")
            .replacingOccurrences(of: "ç", with: "c")
            .replacingOccurrences(of: "ğ", with: "g")

        if normalized.contains("sabah") || normalized.contains("imsak") { return "sabah_saba" }
        if normalized.contains("ogle") { return "ogle_rast" }
        if normalized.contains("ikindi") { return "ikindi_hicaz" }
        if normalized.contains("aksam") { return "aksam_segah" }
        if normalized.contains("yatsi") { return "yatsi_ussak" }
        if normalized.contains("sela") { return "sela" }
        if normalized.contains("dua") { return "ezan_duasi" }
        if normalized.contains("uyari") { return "uyari" }
        return "sabah_saba"
    }

    public func play(soundName: String, isScheduled: Bool = false) {
        // Never allow a manual preview to interrupt scheduled prayer/dua/warning playback
        if !isScheduled && isScheduledPlayback && isPlaying() {
            return
        }

        stop()

        let cleanName = soundName.replacingOccurrences(of: ".mp3", with: "").lowercased()
        guard let url = Bundle.main.url(forResource: cleanName, withExtension: "mp3") ??
                        Bundle.main.url(forResource: cleanName, withExtension: "mp3", subdirectory: "Audio") else {
            print("Sound file not found: \(soundName)")
            return
        }

        do {
            try AVAudioSession.sharedInstance().setActive(true)
            audioPlayer = try AVAudioPlayer(contentsOf: url)
            audioPlayer?.delegate = self
            audioPlayer?.prepareToPlay()
            audioPlayer?.play()
            currentlyPlaying = cleanName
            isScheduledPlayback = isScheduled
        } catch {
            isScheduledPlayback = false
            print("Playback failed: \(error)")
        }
    }

    public func stop() {
        audioPlayer?.stop()
        audioPlayer = nil
        currentlyPlaying = nil
        isScheduledPlayback = false
    }

    public func stopPreviewIfNeeded() {
        if !isScheduledPlayback {
            stop()
        }
    }

    public func isPlaying() -> Bool {
        audioPlayer?.isPlaying == true
    }

    public func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        let previous = currentlyPlaying
        let wasScheduled = isScheduledPlayback
        DispatchQueue.main.async {
            self.currentlyPlaying = nil
            self.isScheduledPlayback = false
            // Play Adhan supplication automatically only after scheduled Adhan playback
            if flag, wasScheduled, let prev = previous,
               (prev.contains("saba") || prev.contains("rast") || prev.contains("hicaz") || prev.contains("segah") || prev.contains("ussak")) {
                if LocalStorageService.shared.isAdhanSupplicationEnabled() {
                    self.play(soundName: "ezan_duasi", isScheduled: true)
                }
            }
        }
    }
}

