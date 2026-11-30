import SwiftUI
import UIKit

@main
struct BatteryMobileApp: App {
    @StateObject private var store = BatteryStore()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(store)
                .preferredColorScheme(.dark)
        }
    }
}

struct BatterySnapshot {
    var level: Int?
    var isCharging = false
    var statusLabel = "讀取中"
    var chargerType = "未連接"
    var healthLabel = "iOS 未提供"
    var technology = "iOS 未提供"
}

struct ChargingSession: Codable, Identifiable {
    let id: UUID
    let start: Date
    var end: Date?
    let startLevel: Int
    var endLevel: Int?

    init(start: Date = .now, startLevel: Int) {
        id = UUID(); self.start = start; self.startLevel = startLevel
    }
}

final class BatteryStore: ObservableObject {
    @Published private(set) var battery = BatterySnapshot()
    @Published private(set) var sessions: [ChargingSession] = []
    private let storageKey = "chargingSessions"

    init() {
        if let data = UserDefaults.standard.data(forKey: storageKey),
           let decoded = try? JSONDecoder().decode([ChargingSession].self, from: data) { sessions = decoded }
        UIDevice.current.isBatteryMonitoringEnabled = true
        NotificationCenter.default.addObserver(self, selector: #selector(refresh), name: UIDevice.batteryLevelDidChangeNotification, object: nil)
        NotificationCenter.default.addObserver(self, selector: #selector(refresh), name: UIDevice.batteryStateDidChangeNotification, object: nil)
        refresh()
    }

    @objc func refresh() {
        let device = UIDevice.current
        let rawLevel = device.batteryLevel
        let level: Int? = rawLevel < 0 ? nil : Int((rawLevel * 100).rounded())
        let state = device.batteryState
        let charging = state == .charging || state == .full
        battery = BatterySnapshot(
            level: level,
            isCharging: charging,
            statusLabel: state == .charging ? "充電中" : state == .full ? "已充滿" : state == .unplugged ? "使用電池" : "狀態未知",
            chargerType: state == .unknown ? "未知" : charging ? "已連接電源" : "未連接"
        )
        if let level, state != .unknown { record(charging: charging, level: level) }
    }

    func clear() { sessions = []; save() }

    private func record(charging: Bool, level: Int) {
        if charging && !sessions.contains(where: { $0.end == nil }) {
            sessions.insert(ChargingSession(startLevel: level), at: 0); save()
        } else if !charging, let index = sessions.firstIndex(where: { $0.end == nil }) {
            sessions[index].end = .now; sessions[index].endLevel = level; save()
        }
    }

    private func save() {
        if let data = try? JSONEncoder().encode(sessions) { UserDefaults.standard.set(data, forKey: storageKey) }
    }
}

private enum Palette {
    static let background = Color(red: 0.082, green: 0.086, blue: 0.094)
    static let panel = Color(red: 0.125, green: 0.133, blue: 0.145)
    static let amber = Color(red: 1, green: 0.769, blue: 0.365)
    static let ink = Color(red: 0.129, green: 0.110, blue: 0.078)
}

struct ContentView: View {
    @State private var tab = 0

    var body: some View {
        TabView(selection: $tab) {
            OverviewView { tab = 1 }
                .tabItem { Label("總覽", systemImage: "square.grid.2x2.fill") }.tag(0)
            HistoryView()
                .tabItem { Label("歷史", systemImage: "clock.arrow.circlepath") }.tag(1)
        }
        .tint(Palette.amber)
    }
}

private struct PageTitle: View {
    let title: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(systemName: "battery.75percent").font(.caption.bold())
                    .foregroundStyle(Palette.ink).padding(6)
                    .background(Palette.amber, in: RoundedRectangle(cornerRadius: 7))
                    .accessibilityHidden(true)
                Text("BATTERY MOBILE").font(.system(.caption, design: .monospaced).bold())
                    .tracking(1.5).foregroundStyle(.secondary)
            }
            Text(title).font(.largeTitle.bold()).accessibilityAddTraits(.isHeader)
        }
    }
}

private struct OverviewView: View {
    @EnvironmentObject private var store: BatteryStore
    let openHistory: () -> Void

    var body: some View {
        let last = store.sessions.first { $0.end != nil }
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                PageTitle(title: "電池總覽")
                BatteryHero(battery: store.battery)
                Text("裝置資訊").font(.headline).accessibilityAddTraits(.isHeader)
                VStack(spacing: 0) {
                    InfoRow(label: "充電來源", value: store.battery.chargerType)
                    Divider()
                    InfoRow(label: "健康狀態", value: store.battery.healthLabel)
                    Divider()
                    InfoRow(label: "電池技術", value: store.battery.technology)
                }
                .padding(.horizontal, 16).background(Palette.panel, in: RoundedRectangle(cornerRadius: 20))
                Button(action: openHistory) {
                    VStack(alignment: .leading, spacing: 9) {
                        HStack {
                            Label("上次充電", systemImage: "clock").font(.headline)
                            Spacer()
                            Image(systemName: "chevron.right").foregroundStyle(Palette.amber)
                        }
                        if let last, let end = last.end {
                            Text(end.formatted(date: .abbreviated, time: .shortened))
                            Text(last.levelRange).monospacedDigit().foregroundStyle(Palette.amber)
                        } else {
                            Text("首次充電完成後會顯示紀錄").foregroundStyle(.secondary)
                        }
                    }.padding(18).background(Palette.panel, in: RoundedRectangle(cornerRadius: 20))
                }.buttonStyle(.plain).accessibilityHint("查看充電歷史")
            }.padding(20).frame(maxWidth: 640)
        }
        .frame(maxWidth: .infinity).background(Palette.background)
        .toolbarBackground(Palette.background, for: .tabBar).toolbarBackground(.visible, for: .tabBar)
    }
}

private struct BatteryHero: View {
    let battery: BatterySnapshot
    @ScaledMetric(relativeTo: .largeTitle) private var size: CGFloat = 76

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("目前電量").font(.headline)
                Spacer()
                Text(battery.statusLabel).font(.caption.bold()).foregroundStyle(Palette.amber)
                    .padding(.horizontal, 12).padding(.vertical, 6).background(Palette.ink, in: Capsule())
            }
            HStack(alignment: .firstTextBaseline, spacing: 4) {
                Text(battery.level.map(String.init) ?? "—")
                    .font(.system(size: size, weight: .black, design: .rounded)).monospacedDigit()
                Text("%").font(.largeTitle.bold())
            }.accessibilityElement(children: .combine)
            Canvas { context, bounds in
                let step = bounds.width / 24.5
                let cells = CGFloat(battery.level ?? 0) * 24 / 100
                for index in 0..<24 {
                    let x = CGFloat(index) * step
                    func bar(_ fraction: CGFloat) -> Path {
                        Path { path in
                            path.move(to: CGPoint(x: x + step * 0.5, y: 0))
                            path.addLine(to: CGPoint(x: x + step * (0.5 + 0.83 * fraction), y: 0))
                            path.addLine(to: CGPoint(x: x + step * 0.83 * fraction, y: bounds.height))
                            path.addLine(to: CGPoint(x: x, y: bounds.height))
                            path.closeSubpath()
                        }
                    }
                    context.fill(bar(1), with: .color(Palette.ink.opacity(0.18)))
                    let fill = max(0, min(1, cells - CGFloat(index)))
                    if fill > 0 { context.fill(bar(fill), with: .color(Palette.ink)) }
                }
            }.frame(height: 27).accessibilityHidden(true)
            Text(battery.chargerType == "未連接" ? "電源未連接" : battery.chargerType).font(.subheadline)
        }.padding(22).foregroundStyle(Palette.ink)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Palette.amber, in: RoundedRectangle(cornerRadius: 24))
    }
}

private struct InfoRow: View {
    let label: String
    let value: String

    var body: some View {
        HStack(alignment: .firstTextBaseline) {
            Text(label).foregroundStyle(.secondary)
            Spacer(minLength: 12)
            Text(value).fontWeight(.semibold).multilineTextAlignment(.trailing)
        }.padding(.vertical, 13)
    }
}

private extension ChargingSession {
    var levelRange: String {
        "\(startLevel)% → \(endLevel.map { "\($0)%" } ?? "…")"
    }
}

private struct HistoryView: View {
    @EnvironmentObject private var store: BatteryStore
    @State private var confirmingClear = false

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 16) {
                HStack(alignment: .bottom) {
                    PageTitle(title: "充電歷史")
                    Spacer()
                    if !store.sessions.isEmpty {
                        Button { confirmingClear = true } label: {
                            Image(systemName: "trash").frame(width: 44, height: 44)
                        }.accessibilityLabel("清除歷史")
                    }
                }
                if store.sessions.isEmpty {
                    VStack(spacing: 12) {
                        Image(systemName: "clock.arrow.circlepath").font(.largeTitle).foregroundStyle(Palette.amber)
                        Text("尚無充電紀錄").font(.title3.bold())
                        Text("連接充電器後會自動開始記錄。").foregroundStyle(.secondary)
                    }.padding(32).frame(maxWidth: .infinity)
                        .background(Palette.panel, in: RoundedRectangle(cornerRadius: 20))
                } else {
                    Text("充電紀錄 · \(store.sessions.count) 次").font(.headline).accessibilityAddTraits(.isHeader)
                    ForEach(store.sessions) { session in
                        VStack(alignment: .leading, spacing: 8) {
                            Text(session.start.formatted(date: .abbreviated, time: .shortened)).foregroundStyle(.secondary)
                            Text(session.levelRange).font(.system(.title2, design: .monospaced).bold()).foregroundStyle(Palette.amber)
                            if let end = session.end {
                                Text("已完成 · \(Duration.seconds(end.timeIntervalSince(session.start)).formatted(.units(allowed: [.hours, .minutes], width: .abbreviated)))")
                            } else {
                                Text("充電中")
                            }
                        }.padding(18).frame(maxWidth: .infinity, alignment: .leading)
                            .background(Palette.panel, in: RoundedRectangle(cornerRadius: 20))
                    }
                }
            }.padding(20).frame(maxWidth: 640)
        }
        .frame(maxWidth: .infinity).background(Palette.background)
        .toolbarBackground(Palette.background, for: .tabBar).toolbarBackground(.visible, for: .tabBar)
        .alert("清除充電歷史？", isPresented: $confirmingClear) {
            Button("取消", role: .cancel) {}
            Button("清除", role: .destructive) { store.clear() }
        } message: { Text("所有本機充電紀錄都會刪除。") }
    }
}
