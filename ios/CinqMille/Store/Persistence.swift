import Foundation

/// Stockage local, un fichier JSON par sujet dans Application Support.
/// Une lecture inexploitable rend `nil` : l'app repart proprement au lieu de planter.
struct Persistence {
    enum Key: String {
        case roster, teams, game, settings
    }

    private let directory = URL.applicationSupportDirectory.appending(path: "cinq-mille")

    private func url(for key: Key) -> URL {
        directory.appending(path: "\(key.rawValue).json")
    }

    func load<T: Decodable>(_ type: T.Type, _ key: Key) -> T? {
        guard let data = try? Data(contentsOf: url(for: key)) else { return nil }
        return try? JSONDecoder().decode(type, from: data)
    }

    func save<T: Encodable>(_ value: T, _ key: Key) throws {
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        try JSONEncoder().encode(value).write(to: url(for: key), options: .atomic)
    }

    func delete(_ key: Key) {
        try? FileManager.default.removeItem(at: url(for: key))
    }
}
