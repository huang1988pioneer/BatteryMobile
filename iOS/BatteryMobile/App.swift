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
    var level: Int = 0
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
        let level = rawLevel < 0 ? 0 : Int((rawLevel * 100).rounded())
        let state = device.batteryState
        let charging = state == .charging || state == .full
        battery = BatterySnapshot(
            level: level,
            isCharging: charging,
            statusLabel: state == .charging ? "充電中" : state == .full ? "已充滿" : state == .unplugged ? "使用電池" : "狀態未知",
            chargerType: charging ? "已連接電源" : "未連接"
        )
        record(charging: charging, level: level)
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

struct ContentView: View {
    @EnvironmentObject private var store: BatteryStore

    var body: some View {
        TabView {
            OverviewView().tabItem { Label("總覽", systemImage: "house.fill") }
            HistoryView().tabItem { Label("歷史", systemImage: "clock.arrow.circlepath") }
        }
        .tint(.mint)
    }
}

struct OverviewView: View {
    @EnvironmentObject private var store: BatteryStore
    private var battery: BatterySnapshot { store.battery }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                HStack {
                    Image(systemName: "bolt.fill").font(.title2).foregroundStyle(.mint)
                    VStack(alignment: .leading) {
                        Text("BATTERY MOBILE").font(.caption).tracking(2).foregroundStyle(.mint)
                        Text("電池狀態").font(.largeTitle.bold())
                    }
                }
                BatteryHero(battery: battery)
                LastCharge(sessions: store.sessions)
                Text("即時數據").font(.headline)
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                    Metric(title: "電池電量", value: "\(battery.level)%", icon: "battery.100percent")
                    Metric(title: "充電來源", value: battery.chargerType, icon: "bolt.fill")
                    Metric(title: "健康狀態", value: battery.healthLabel, icon: "heart.text.square")
                    Metric(title: "電池技術", value: battery.technology, icon: "battery.75percent")
                }
                Text("iOS 僅允許一般 App 讀取電量與充電狀態，不提供電流、電壓、溫度或完整充電歷史。充電紀錄會從安裝本 App 後開始記錄。")
                    .font(.footnote).foregroundStyle(.secondary)
            }.padding(20)
        }
    }
}

struct BatteryHero: View {
    let battery: BatterySnapshot
    var body: some View {
        HStack(spacing: 24) {
            ZStack {
                Circle().stroke(.gray.opacity(0.25), lineWidth: 13)
                Circle().trim(from: 0, to: CGFloat(battery.level) / 100).stroke(.mint, style: StrokeStyle(lineWidth: 13, lineCap: .round)).rotationEffect(.degrees(-90))
                VStack { Text("\(battery.level)%").font(.title.bold()); Text(battery.statusLabel).font(.caption).foregroundStyle(.mint) }
            }.frame(width: 138, height: 138)
            VStack(alignment: .trailing, spacing: 12) {
                Text(battery.isCharging ? "正在充電" : "電池供電").font(.caption.bold()).padding(.horizontal, 12).padding(.vertical, 7).background(.mint.opacity(0.15), in: Capsule()).foregroundStyle(.mint)
                Text(battery.chargerType).font(.title3.bold()).multilineTextAlignment(.trailing)
                Text("即時讀取").foregroundStyle(.secondary)
            }.frame(maxWidth: .infinity, alignment: .trailing)
        }.padding(22).background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 28))
    }
}

struct LastCharge: View {
    let sessions: [ChargingSession]
    var body: some View {
        let completed = sessions.first(where: { $0.end != nil })
        VStack(alignment: .leading, spacing: 9) {
            Label("上次充電", systemImage: "timer").font(.headline)
            if let item = completed, let end = item.end {
                Text(end.formatted(date: .abbreviated, time: .shortened)).font(.title3.bold())
                Text("\(item.startLevel)% → \(item.endLevel ?? item.startLevel)%").foregroundStyle(.mint)
            } else {
                Text("尚無紀錄").font(.title3.bold())
                Text("下次連接充電器後會自動建立充電紀錄").foregroundStyle(.secondary)
            }
        }.frame(maxWidth: .infinity, alignment: .leading).padding(20).background(.mint.opacity(0.11), in: RoundedRectangle(cornerRadius: 22))
    }
}

struct Metric: View {
    let title: String; let value: String; let icon: String
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Image(systemName: icon).foregroundStyle(.mint)
            Text(title).font(.caption).foregroundStyle(.secondary)
            Text(value).font(.headline).lineLimit(2)
        }.frame(maxWidth: .infinity, minHeight: 110, alignment: .leading).padding(16).background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 18))
    }
}

struct HistoryView: View {
    @EnvironmentObject private var store: BatteryStore
    var body: some View {
        NavigationStack {
            List {
                if store.sessions.isEmpty {
                    VStack(spacing: 12) {
                        Image(systemName: "clock.arrow.circlepath").font(.largeTitle).foregroundStyle(.mint)
                        Text("還沒有充電紀錄").font(.headline)
                        Text("連接充電器後，Battery Mobile 會自動記錄").font(.footnote).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, minHeight: 220)
                    .listRowBackground(Color.clear)
                }
                ForEach(store.sessions) { session in
                    VStack(alignment: .leading, spacing: 7) {
                        HStack { Text(session.start.formatted(date: .abbreviated, time: .shortened)).fontWeight(.semibold); Spacer(); Text(session.end == nil ? "充電中" : "已完成").foregroundStyle(.mint) }
                        Text("\(session.startLevel)% → \(session.endLevel.map { "\($0)%" } ?? "—")").foregroundStyle(.secondary)
                    }.padding(.vertical, 4)
                }
            }.navigationTitle("充電歷史").toolbar {
                if !store.sessions.isEmpty { Button("清除", role: .destructive) { store.clear() } }
            }
        }
    }
}
