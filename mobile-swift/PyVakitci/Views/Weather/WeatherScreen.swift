import SwiftUI

private enum WeatherIconKind {
    case clear
    case partlyCloudy
    case cloudy
    case rain
    case snow
    case thunderstorm

    static func fromWmoCode(_ code: Int) -> WeatherIconKind {
        switch code {
        case 0: return .clear
        case 1, 2: return .partlyCloudy
        case 3, 45, 48: return .cloudy
        case 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82: return .rain
        case 71, 73, 75, 77, 85, 86: return .snow
        case 95, 96, 99: return .thunderstorm
        default: return .clear
        }
    }
}

public struct WeatherScreen: View {
    @ObservedObject private var loc = LocalizationManager.shared
    @State private var showAutoSyncTip: Bool = false
    public let location: SelectedLocation
    public let weatherData: WeatherData
    public let colors: AppThemeColors
    public let isLight: Bool
    public let isRefreshing: Bool
    public let isAutoSyncEnabled: Bool
    public let onToggleAutoSync: (Bool) -> Void
    public let onRefresh: () -> Void

    public init(
        location: SelectedLocation,
        weatherData: WeatherData,
        colors: AppThemeColors,
        isLight: Bool = true,
        isRefreshing: Bool = false,
        isAutoSyncEnabled: Bool = false,
        onToggleAutoSync: @escaping (Bool) -> Void = { _ in },
        onRefresh: @escaping () -> Void = {}
    ) {
        self.location = location
        self.weatherData = weatherData
        self.colors = colors
        self.isLight = isLight
        self.isRefreshing = isRefreshing
        self.isAutoSyncEnabled = isAutoSyncEnabled
        self.onToggleAutoSync = onToggleAutoSync
        self.onRefresh = onRefresh
    }

    private var topLocationText: String {
        if !location.cityName.isEmpty && location.cityName.caseInsensitiveCompare(location.districtName) != .orderedSame {
            return "\(location.countryName) • \(location.cityName)"
        }
        return location.countryName
    }

    private var districtTitle: String {
        location.districtName.isEmpty ? location.cityName : location.districtName
    }

    public var body: some View {
        let todayIso = TimeUtil.getTodayString()
        let todayTargetId = weatherData.daily.first(where: { $0.date >= todayIso })?.id ?? weatherData.daily.first?.id
        let subtleText = isLight ? Color(red: 0.39, green: 0.45, blue: 0.55) : Color(red: 0.58, green: 0.64, blue: 0.72)
        let cardBorder = isLight ? Color(red: 0.89, green: 0.91, blue: 0.94) : Color(red: 0.20, green: 0.25, blue: 0.33).opacity(0.6)
        let cardBg = isLight ? Color(red: 0.97, green: 0.98, blue: 0.99) : colors.surface
        let todayRowBg = isLight ? Color(red: 0.94, green: 0.96, blue: 1.0) : Color(red: 0.12, green: 0.23, blue: 0.54).opacity(0.55)
        let emeraldGreen = Color(red: 16.0 / 255.0, green: 185.0 / 255.0, blue: 129.0 / 255.0)
        let autoSyncTip = loc.tr(isAutoSyncEnabled ? "w_auto_sync_on_tip" : "w_auto_sync_off_tip")

        VStack(spacing: 12) {
                // 1. Location Header & Auto-Sync Toggle
                HStack(alignment: .center, spacing: 6) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(topLocationText)
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(subtleText)
                            .lineLimit(1)
                        Text(districtTitle)
                            .font(.system(size: 20, weight: .bold))
                            .foregroundColor(colors.text)
                            .lineLimit(1)
                    }
                    Spacer()
                    Button(action: {
                        onToggleAutoSync(!isAutoSyncEnabled)
                    }) {
                        HStack(spacing: 5) {
                            Image(systemName: "arrow.triangle.2.circlepath")
                                .font(.system(size: 12, weight: .semibold))
                            Text(loc.tr("w_auto_sync"))
                                .font(.system(size: 12, weight: .semibold))
                                .lineLimit(1)
                        }
                        .foregroundColor(isAutoSyncEnabled ? .white : colors.text)
                        .padding(.horizontal, 11)
                        .padding(.vertical, 7)
                        .background(isAutoSyncEnabled ? emeraldGreen : cardBg)
                        .overlay(
                            RoundedRectangle(cornerRadius: 8)
                                .stroke(isAutoSyncEnabled ? emeraldGreen : cardBorder, lineWidth: 1)
                        )
                        .cornerRadius(8)
                    }
                    .buttonStyle(.plain)
                    .disabled(isRefreshing && !isAutoSyncEnabled)
                    .help(autoSyncTip)
                    .accessibilityHint(autoSyncTip)

                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            showAutoSyncTip.toggle()
                        }
                    }) {
                        Image(systemName: "info.circle")
                            .font(.system(size: 15, weight: .medium))
                            .foregroundColor(isAutoSyncEnabled ? emeraldGreen : subtleText)
                            .frame(width: 28, height: 28)
                    }
                    .buttonStyle(.plain)
                    .help(autoSyncTip)
                    .accessibilityLabel(autoSyncTip)
                }

                if showAutoSyncTip {
                    HStack(spacing: 6) {
                        Image(systemName: isAutoSyncEnabled ? "checkmark.circle.fill" : "clock.arrow.2.circlepath")
                            .font(.system(size: 12))
                            .foregroundColor(isAutoSyncEnabled ? emeraldGreen : subtleText)
                        Text(autoSyncTip)
                            .font(.system(size: 11))
                            .foregroundColor(subtleText)
                            .fixedSize(horizontal: false, vertical: true)
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, 10)
                    .padding(.vertical, 7)
                    .background(cardBg)
                    .overlay(
                        RoundedRectangle(cornerRadius: 8)
                            .stroke(isAutoSyncEnabled ? emeraldGreen.opacity(0.5) : cardBorder, lineWidth: 1)
                    )
                    .cornerRadius(8)
                    .onTapGesture {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            showAutoSyncTip = false
                        }
                    }
                }

                // 2. Current Weather Hero Card
                let heroGradient = isLight
                    ? [Color(red: 0.01, green: 0.52, blue: 0.78), Color(red: 0.15, green: 0.39, blue: 0.92)]
                    : [Color(red: 0.06, green: 0.09, blue: 0.16), Color(red: 0.12, green: 0.23, blue: 0.54)]
                let heroBorder = isLight
                    ? Color(red: 0.58, green: 0.77, blue: 0.99)
                    : Color(red: 0.22, green: 0.74, blue: 0.97).opacity(0.45)

                HStack(alignment: .center) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("\(Int(weatherData.current.temperature.rounded()))°C")
                            .font(.system(size: 42, weight: .bold, design: .rounded))
                            .foregroundColor(.white)

                        Text(loc.weatherDescription(code: weatherData.current.weatherCode))
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(Color(red: 0.88, green: 0.95, blue: 1.0))

                        if let todayForecast = weatherData.daily.first(where: { $0.date >= todayIso }) ?? weatherData.daily.first {
                            Text("\(loc.tr("w_high")): \(Int(todayForecast.maxTemp.rounded()))°   •   \(loc.tr("w_low")): \(Int(todayForecast.minTemp.rounded()))°")
                                .font(.system(size: 12))
                                .foregroundColor(Color(red: 0.73, green: 0.90, blue: 0.99))
                                .padding(.top, 2)
                        }
                    }

                    Spacer()

                    WeatherIconView(
                        kind: WeatherIconKind.fromWmoCode(weatherData.current.weatherCode),
                        isDay: weatherData.current.isDay,
                        size: 74
                    )
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 18)
                .background(
                    LinearGradient(
                        colors: heroGradient,
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 16)
                        .stroke(heroBorder, lineWidth: 1)
                )
                .cornerRadius(16)
                .shadow(color: Color.black.opacity(0.08), radius: 4, y: 2)

                // 3. Detail Metric Cards (Feels Like, Humidity, Wind)
                HStack(spacing: 8) {
                    weatherDetailBox(
                        label: loc.tr("w_feels"),
                        value: "\(Int(weatherData.current.apparentTemperature.rounded()))°C",
                        labelColor: subtleText,
                        valueColor: colors.text,
                        bgColor: cardBg,
                        borderColor: cardBorder
                    )
                    weatherDetailBox(
                        label: loc.tr("w_humidity"),
                        value: "%\(weatherData.current.humidity)",
                        labelColor: subtleText,
                        valueColor: colors.text,
                        bgColor: cardBg,
                        borderColor: cardBorder
                    )
                    weatherDetailBox(
                        label: loc.tr("w_wind"),
                        value: "\(Int(weatherData.current.windSpeed.rounded())) \(loc.tr("w_wind_unit"))",
                        labelColor: subtleText,
                        valueColor: colors.text,
                        bgColor: cardBg,
                        borderColor: cardBorder
                    )
                }

                // 4. Multi-Day Forecast List (auto-scrolls to today, expands rows cleanly when few days exist)
                GeometryReader { listProxy in
                    let count = max(weatherData.daily.count, 1)
                    let totalSpacing = CGFloat(max(count - 1, 0)) * 6
                    let rowMinHeight = max(46, min(68, (listProxy.size.height - totalSpacing) / CGFloat(count)))

                    ScrollViewReader { proxy in
                        ScrollView(showsIndicators: false) {
                            LazyVStack(spacing: 6) {
                                ForEach(Array(weatherData.daily.enumerated()), id: \.element.id) { idx, forecast in
                                    let isTodayRow = (forecast.date == todayIso) || (forecast.date.isEmpty && idx == 0)
                                    let dayLabel = formatDayLabel(forecast: forecast, todayIso: todayIso, index: idx)
                                    let baseDesc = loc.weatherDescription(code: forecast.weatherCode)
                                    let descText = forecast.precipitationProbability >= 20
                                        ? "\(baseDesc) (%\(forecast.precipitationProbability))"
                                        : baseDesc

                                    HStack(spacing: 8) {
                                        Text(dayLabel)
                                            .font(.system(size: 13, weight: isTodayRow ? .bold : .medium))
                                            .foregroundColor(colors.text)
                                            .frame(width: 82, alignment: .leading)
                                            .lineLimit(1)

                                        WeatherIconView(
                                            kind: WeatherIconKind.fromWmoCode(forecast.weatherCode),
                                            isDay: true,
                                            size: 26
                                        )

                                        Text(descText)
                                            .font(.system(size: 12))
                                            .foregroundColor(subtleText)
                                            .lineLimit(1)
                                            .frame(maxWidth: .infinity, alignment: .leading)

                                        Text("\(Int(forecast.maxTemp.rounded()))° / \(Int(forecast.minTemp.rounded()))°")
                                            .font(.system(size: 13, weight: .bold))
                                            .foregroundColor(colors.text)
                                    }
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 10)
                                    .frame(minHeight: rowMinHeight)
                                    .background(isTodayRow ? todayRowBg : cardBg)
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(cardBorder, lineWidth: 1)
                                    )
                                    .cornerRadius(10)
                                    .id(forecast.id)
                                }
                            }
                        }
                        .onAppear {
                            if let targetId = todayTargetId {
                                proxy.scrollTo(targetId, anchor: .top)
                            }
                        }
                        .onChange(of: todayTargetId) { newId in
                            if let targetId = newId {
                                proxy.scrollTo(targetId, anchor: .top)
                            }
                        }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .padding(.horizontal, 16)
        .padding(.top, 12)
        .padding(.bottom, 12)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(colors.background.ignoresSafeArea())
    }

    private func formatDayLabel(forecast: DailyForecast, todayIso: String, index: Int) -> String {
        if forecast.date == todayIso || (forecast.date.isEmpty && index == 0) {
            return loc.tr("w_today")
        }
        let fullName = loc.localizedDayName(for: forecast.date, fallback: forecast.dayName)
        if let d = TimeUtil.parseDate(forecast.date), let todayDt = TimeUtil.parseDate(todayIso) {
            let diffDays = Calendar.current.dateComponents([.day], from: todayDt, to: d).day ?? 0
            if diffDays < 0 || diffDays >= 7 {
                let shortFmt = DateFormatter()
                shortFmt.dateFormat = "dd.MM"
                return "\(shortFmt.string(from: d)) \(String(fullName.prefix(3)))"
            }
        }
        return fullName
    }

    private func weatherDetailBox(
        label: String,
        value: String,
        labelColor: Color,
        valueColor: Color,
        bgColor: Color,
        borderColor: Color
    ) -> some View {
        VStack(spacing: 2) {
            Text(label)
                .font(.system(size: 11))
                .foregroundColor(labelColor)
                .lineLimit(1)
            Text(value)
                .font(.system(size: 15, weight: .bold))
                .foregroundColor(valueColor)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .padding(.horizontal, 6)
        .background(bgColor)
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(borderColor, lineWidth: 1)
        )
        .cornerRadius(10)
    }
}

/// Animated vector weather icon matching the desktop widget.
private struct WeatherIconView: View {
    let kind: WeatherIconKind
    let isDay: Bool
    let size: CGFloat

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 24.0)) { timeline in
            let t = timeline.date.timeIntervalSinceReferenceDate
            let phase = (t * 1.2).truncatingRemainder(dividingBy: .pi * 2.0)
            let pulse = (sin(phase) + 1.0) * 0.5
            let drift = sin(phase) * 2.5

            Canvas { ctx, canvasSize in
                let scale = min(canvasSize.width, canvasSize.height) / 44.0
                ctx.translateBy(x: canvasSize.width / 2.0, y: canvasSize.height / 2.0)
                ctx.scaleBy(x: scale, y: scale)

                switch kind {
                case .clear:
                    if isDay {
                        for i in 0..<8 {
                            let ang = phase * 0.5 + Double(i) * (.pi / 4.0)
                            let r1 = 14.0
                            let r2 = 19.0 + pulse * 1.5
                            var ray = Path()
                            ray.move(to: CGPoint(x: r1 * cos(ang), y: r1 * sin(ang)))
                            ray.addLine(to: CGPoint(x: r2 * cos(ang), y: r2 * sin(ang)))
                            ctx.stroke(ray, with: .color(Color(red: 0.98, green: 0.75, blue: 0.14).opacity(0.78)), style: StrokeStyle(lineWidth: 2.2, lineCap: .round))
                        }
                        let glowR = 15.0 + pulse * 2.0
                        ctx.fill(Path(ellipseIn: CGRect(x: -glowR, y: -glowR, width: glowR * 2, height: glowR * 2)),
                                 with: .color(Color(red: 0.98, green: 0.75, blue: 0.14).opacity(0.24)))
                        ctx.fill(Path(ellipseIn: CGRect(x: -11, y: -11, width: 22, height: 22)),
                                 with: .color(Color(red: 0.98, green: 0.80, blue: 0.08)))
                    } else {
                        ctx.fill(Path(ellipseIn: CGRect(x: -11.5, y: -11.5, width: 23, height: 23)),
                                 with: .color(Color(red: 1.0, green: 0.94, blue: 0.54)))
                        ctx.fill(Path(ellipseIn: CGRect(x: -14, y: -12, width: 19, height: 19)),
                                 with: .color(Color(red: 0.12, green: 0.23, blue: 0.54)))
                    }
                case .partlyCloudy:
                    ctx.fill(Path(ellipseIn: CGRect(x: -15.5, y: -15.5, width: 19, height: 19)),
                             with: .color(Color(red: 0.98, green: 0.80, blue: 0.08)))
                    drawCloud(&ctx, x: drift * 0.6, y: 4.0, color: Color(red: 0.95, green: 0.96, blue: 0.98))
                case .cloudy:
                    drawCloud(&ctx, x: -3.0, y: -2.0, color: Color(red: 0.58, green: 0.64, blue: 0.72).opacity(0.78))
                    drawCloud(&ctx, x: drift * 0.6, y: 4.0, color: Color(red: 0.89, green: 0.91, blue: 0.94))
                case .rain:
                    drawCloud(&ctx, x: drift * 0.5, y: -2.0, color: Color(red: 0.58, green: 0.64, blue: 0.72))
                    for (i, xOff) in [-8.0, 0.0, 8.0].enumerated() {
                        let yOff = (phase * 6.0 + Double(i) * 3.0).truncatingRemainder(dividingBy: 10.0)
                        var drop = Path()
                        drop.move(to: CGPoint(x: xOff, y: 8.0 + yOff))
                        drop.addLine(to: CGPoint(x: xOff - 2.0, y: 13.0 + yOff))
                        ctx.stroke(drop, with: .color(Color(red: 0.22, green: 0.74, blue: 0.97)), style: StrokeStyle(lineWidth: 2.0, lineCap: .round))
                    }
                case .snow:
                    drawCloud(&ctx, x: drift * 0.5, y: -2.0, color: Color(red: 0.80, green: 0.84, blue: 0.88))
                    for (i, xOff) in [-8.0, 0.0, 8.0].enumerated() {
                        let yOff = (phase * 4.0 + Double(i) * 3.0).truncatingRemainder(dividingBy: 10.0)
                        ctx.fill(Path(ellipseIn: CGRect(x: xOff - 2, y: 7.0 + yOff, width: 4, height: 4)), with: .color(.white))
                    }
                case .thunderstorm:
                    drawCloud(&ctx, x: drift * 0.5, y: -3.0, color: Color(red: 0.39, green: 0.45, blue: 0.55))
                    var bolt = Path()
                    bolt.move(to: CGPoint(x: 1, y: 4))
                    bolt.addLine(to: CGPoint(x: -4, y: 12))
                    bolt.addLine(to: CGPoint(x: 0, y: 12))
                    bolt.addLine(to: CGPoint(x: -2, y: 19))
                    bolt.addLine(to: CGPoint(x: 5, y: 10))
                    bolt.addLine(to: CGPoint(x: 1, y: 10))
                    bolt.closeSubpath()
                    ctx.fill(bolt, with: .color(Color(red: 0.98, green: 0.80, blue: 0.08)))
                }
            }
        }
        .frame(width: size, height: size)
    }

    private func drawCloud(_ ctx: inout GraphicsContext, x: Double, y: Double, color: Color) {
        let rect = Path(roundedRect: CGRect(x: x - 13, y: y - 2, width: 26, height: 11), cornerRadius: 5)
        let left = Path(ellipseIn: CGRect(x: x - 12, y: y - 11, width: 14, height: 14))
        let right = Path(ellipseIn: CGRect(x: x - 5, y: y - 14, width: 16, height: 16))
        ctx.fill(rect, with: .color(color))
        ctx.fill(left, with: .color(color))
        ctx.fill(right, with: .color(color))
    }
}
