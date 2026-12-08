// Sessiz filmi ses dosyasıyla birleştirir; görüntü yeniden kodlanmaz.
// Kullanım: swift mux.swift <video.mp4> <ses.m4a> <çıktı.mp4>
import AVFoundation
import Foundation

let a = CommandLine.arguments
guard a.count == 4 else { print("kullanım: swift mux.swift <video.mp4> <ses.m4a> <çıktı.mp4>"); exit(1) }
let video = AVURLAsset(url: URL(fileURLWithPath: a[1])), audio = AVURLAsset(url: URL(fileURLWithPath: a[2]))
let outURL = URL(fileURLWithPath: a[3])
try? FileManager.default.removeItem(at: outURL)

let sem = DispatchSemaphore(value: 0)
Task {
  do {
    let comp = AVMutableComposition()
    let vt = try await video.loadTracks(withMediaType: .video)[0], at = try await audio.loadTracks(withMediaType: .audio)[0]
    let dur = try await video.load(.duration)
    let range = CMTimeRange(start: .zero, duration: dur)
    try comp.addMutableTrack(withMediaType: .video, preferredTrackID: kCMPersistentTrackID_Invalid)!.insertTimeRange(range, of: vt, at: .zero)
    try comp.addMutableTrack(withMediaType: .audio, preferredTrackID: kCMPersistentTrackID_Invalid)!.insertTimeRange(range, of: at, at: .zero)
    let ex = AVAssetExportSession(asset: comp, presetName: AVAssetExportPresetPassthrough)!
    ex.shouldOptimizeForNetworkUse = true
    try await ex.export(to: outURL, as: .mp4)
    print("yazıldı: \(a[3])")
  } catch { print("hata: \(error)"); exit(1) }
  sem.signal()
}
sem.wait()
