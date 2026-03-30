// iosApp/iosApp/ContentView.swift
//
// Wires the shared KMP module into SwiftUI.
// Uses SKIE (https://skie.touchlab.co) to consume Kotlin StateFlow
// as @Published / AsyncStream seamlessly in Swift.
//
// If you prefer not to use SKIE, replace StateFlow collection with
// the KMMViewModel pattern or manual Task { for await in flow.}.

import SwiftUI
import shared   // KMP framework

// ---------------------------------------------------------------------------
// MARK: - App entry
// ---------------------------------------------------------------------------

@main
struct HasApp: App {
    init() {
        // Initialise Koin DI (shared + iOS platform modules)
        KoinKt.doInitKoin()
    }
    var body: some Scene {
        WindowGroup { ContentView() }
    }
}

// ---------------------------------------------------------------------------
// MARK: - Root navigation (tab bar)
// ---------------------------------------------------------------------------

struct ContentView: View {
    var body: some View {
        TabView {
            MainScreenView()
                .tabItem {
                    Label("Departures", systemImage: "bus.fill")
                }
            AdminScreenView()
                .tabItem {
                    Label("Routes", systemImage: "gear")
                }
        }
        .accentColor(Color("Amber"))
        .preferredColorScheme(.dark)
    }
}

// ---------------------------------------------------------------------------
// MARK: - Main screen (departures list)
// ---------------------------------------------------------------------------

struct MainScreenView: View {
    @StateObject private var vm = MainViewModelWrapper()

    var body: some View {
        NavigationStack {
            Group {
                if vm.items.isEmpty {
                    emptyState
                } else {
                    List(vm.items, id: \.route.id) { item in
                        RouteRow(item: item) { vm.refreshRoute(item.route) }
                            .listRowBackground(Color("Surface2"))
                            .listRowSeparator(.hidden)
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .navigationTitle("HÄS")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button { vm.refreshAll() } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                }
            }
            .background(Color("Surface"))
        }
    }

    private var emptyState: some View {
        VStack(spacing: 12) {
            Text("🚏").font(.system(size: 40))
            Text("No routes yet.\nGo to Routes to add one.")
                .foregroundColor(Color("TextDim"))
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

struct RouteRow: View {
    let item: RouteUiItem
    let onRefresh: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            // Left amber accent
            Rectangle()
                .fill(Color("Amber"))
                .frame(width: 3)
                .cornerRadius(2)

            VStack(alignment: .leading, spacing: 3) {
                Text(item.route.name)
                    .font(.system(.subheadline, design: .monospaced).bold())
                    .foregroundColor(Color("TextPrimary"))
                Text("\(item.route.sourceStop.name) → \(item.route.destinationName)")
                    .font(.caption)
                    .foregroundColor(Color("TextDim"))
                    .lineLimit(1)
            }

            Spacer()

            if let dep = item.departure {
                HStack(spacing: 6) {
                    Text(vehicleEmoji(dep.lineProduct))
                        .font(.system(size: 14))
                    Text(dep.lineName)
                        .font(.system(.subheadline, design: .monospaced).bold())
                        .foregroundColor(Color("Amber"))
                }
                .padding(.horizontal, 10).padding(.vertical, 6)
                .background(Color("Surface3"))
                .cornerRadius(8)

                VStack(alignment: .trailing, spacing: 1) {
                    Text("\(dep.minutesUntilArrival)")
                        .font(.system(size: 24, design: .monospaced).bold())
                        .foregroundColor(arrivalColor(dep.minutesUntilArrival))
                    Text("min")
                        .font(.system(size: 10))
                        .foregroundColor(Color("TextDim"))
                }
            }

            Button(action: onRefresh) {
                Image(systemName: item.isLoading ? "arrow.clockwise.circle.fill" : "arrow.clockwise")
                    .foregroundColor(item.isLoading ? Color("Amber") : Color("TextDim"))
            }
            .buttonStyle(.plain)
        }
        .padding(.vertical, 12)
    }

    private func arrivalColor(_ min: Int32) -> Color {
        switch min {
        case ..<2: return Color("LineRed")
        case ..<5: return Color("Amber")
        default:   return Color("TextPrimary")
        }
    }

    private func vehicleEmoji(_ product: LineProduct) -> String {
        switch product {
        case .bus:      return "🚌"
        case .suburban: return "🚆"
        case .subway:   return "🚇"
        case .tram:     return "🚊"
        case .ferry:    return "⛴"
        default:        return "🚐"
        }
    }
}

// ---------------------------------------------------------------------------
// MARK: - Admin screen (route management)
// ---------------------------------------------------------------------------

struct AdminScreenView: View {
    @StateObject private var vm = AdminViewModelWrapper()
    @State private var showAddSheet = false
    @State private var editingRoute: Route? = nil
    @State private var deletingRoute: Route? = nil

    var body: some View {
        NavigationStack {
            List(vm.routes, id: \.id) { route in
                AdminRouteRow(
                    route: route,
                    onEdit:   { editingRoute = route; showAddSheet = true },
                    onDelete: { deletingRoute = route }
                )
                .listRowBackground(Color("Surface2"))
                .listRowSeparator(.hidden)
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
            .navigationTitle("Routes")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button { editingRoute = nil; showAddSheet = true } label: {
                        Image(systemName: "plus")
                    }
                }
            }
            .background(Color("Surface"))
        }
        .sheet(isPresented: $showAddSheet) {
            RouteFormSheet(existingRoute: editingRoute, vm: vm) {
                showAddSheet = false; editingRoute = nil
            }
        }
        .confirmationDialog(
            "Delete \"\(deletingRoute?.name ?? "")\"?",
            isPresented: Binding(get: { deletingRoute != nil }, set: { if !$0 { deletingRoute = nil } }),
            titleVisibility: .visible
        ) {
            Button("Delete", role: .destructive) {
                if let id = deletingRoute?.id { vm.deleteRoute(id: id) }
                deletingRoute = nil
            }
        }
    }
}

struct AdminRouteRow: View {
    let route: Route
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 3) {
                Text(route.name)
                    .font(.system(.subheadline, design: .monospaced).bold())
                    .foregroundColor(Color("TextPrimary"))
                Text("\(route.sourceStop.name) → \(route.destinationName)")
                    .font(.caption)
                    .foregroundColor(Color("TextDim"))
                    .lineLimit(1)
            }
            Spacer()
            Button(action: onEdit)   { Image(systemName: "pencil").foregroundColor(Color("TextDim")) }.buttonStyle(.plain)
            Button(action: onDelete) { Image(systemName: "trash").foregroundColor(Color("LineRed").opacity(0.7)) }.buttonStyle(.plain)
        }
        .padding(.vertical, 10)
    }
}

struct RouteFormSheet: View {
    let existingRoute: Route?
    @ObservedObject var vm: AdminViewModelWrapper
    let onDismiss: () -> Void

    @State private var name = ""
    @State private var selectedSource: Stop? = nil
    @State private var destQuery = ""
    @State private var selectedDest: Stop? = nil
    @State private var showSourcePicker = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Route name") {
                    TextField("e.g. BOS, Gym, Work…", text: $name)
                }
                Section("Source stop") {
                    if showSourcePicker {
                        ForEach(vm.nearbyStops, id: \.id) { stop in
                            Button(stop.name) { selectedSource = stop; showSourcePicker = false }
                        }
                    } else {
                        Button(selectedSource?.name ?? "Pick nearby stop…") {
                            showSourcePicker = true
                            vm.loadNearbyStops(lat: 52.468, lng: 13.322)
                        }
                        .foregroundColor(selectedSource != nil ? Color("TextPrimary") : Color("Amber"))
                    }
                }
                Section("Destination") {
                    TextField("Search stop or address…", text: $destQuery)
                        .onChange(of: destQuery) { vm.searchDestination(query: $0) }
                    if selectedDest == nil {
                        ForEach(vm.searchResults, id: \.id) { stop in
                            Button(stop.name) { selectedDest = stop; destQuery = stop.name }
                        }
                    }
                }
            }
            .navigationTitle(existingRoute != nil ? "Edit route" : "Add route")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", action: onDismiss)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        guard let src = selectedSource, let dest = selectedDest, !name.isEmpty else { return }
                        if let existing = existingRoute {
                            vm.updateRoute(id: existing.id, name: name, sourceStop: src, destinationName: destQuery, destStop: dest)
                        } else {
                            vm.addRoute(name: name, sourceStop: src, destinationName: destQuery, destStop: dest)
                        }
                        onDismiss()
                    }
                    .disabled(name.isEmpty || selectedSource == nil || selectedDest == nil)
                }
            }
        }
        .onAppear {
            name = existingRoute?.name ?? ""
            selectedSource = existingRoute?.sourceStop
            destQuery = existingRoute?.destinationName ?? ""
        }
    }
}

// ---------------------------------------------------------------------------
// MARK: - ViewModel wrappers (StateFlow → @Published via SKIE)
// ---------------------------------------------------------------------------
// With SKIE, Kotlin StateFlow<T> becomes AsyncStream<T> automatically.
// Wrap in ObservableObject for SwiftUI.

@MainActor
class MainViewModelWrapper: ObservableObject {
    private let vm = MainViewModel(
        routeRepo:     Koin.shared.get(),
        departureRepo: Koin.shared.get()
    )
    @Published var items: [RouteUiItem] = []

    init() {
        Task {
            for await value in vm.uiItems {  // SKIE turns StateFlow into AsyncStream
                self.items = value
            }
        }
    }
    func refreshAll()             { vm.refreshAll() }
    func refreshRoute(_ route: Route) { vm.refreshRoute(route: route) }
}

@MainActor
class AdminViewModelWrapper: ObservableObject {
    private let vm = AdminViewModel(
        routeRepo: Koin.shared.get(),
        api:       Koin.shared.get()
    )
    @Published var routes: [Route]        = []
    @Published var nearbyStops: [Stop]    = []
    @Published var searchResults: [Stop]  = []

    init() {
        Task {
            for await value in vm.routes       { self.routes       = value }
        }
        Task {
            for await value in vm.nearbyStops  { self.nearbyStops  = value }
        }
        Task {
            for await value in vm.searchResults { self.searchResults = value }
        }
    }
    func loadNearbyStops(lat: Double, lng: Double) { vm.loadNearbyStops(lat: lat, lng: lng) }
    func searchDestination(query: String)          { vm.searchDestination(query: query) }
    func addRoute(name: String, sourceStop: Stop, destinationName: String, destStop: Stop) {
        vm.addRoute(name: name, sourceStop: sourceStop, destinationName: destinationName, destStop: destStop)
    }
    func updateRoute(id: Long, name: String, sourceStop: Stop, destinationName: String, destStop: Stop) {
        vm.updateRoute(id: id, name: name, sourceStop: sourceStop, destinationName: destinationName, destStop: destStop)
    }
    func deleteRoute(id: Long) { vm.deleteRoute(id: id) }
}
