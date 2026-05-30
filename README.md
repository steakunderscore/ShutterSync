# ShutterSync 📸⚡

**ShutterSync** is a lightning-fast, highly focused utility designed for photographers and videographers to rapidly import, verify, and track media files from external SD cards or direct USB-connected cameras to local storage. 

Rather than focusing on heavy security-oriented ledgers or complex cloud sync layers, ShutterSync prioritizes speed, ease of use, and local asset integrity.

---

## 🚀 Key Value & Core Purpose
*   **Rapid Importing**: Optimized to detect and quickly route backups from cameras and registered SD Cards.
*   **Media Integrity Verification**: Optional lightweight checks (with custom preferences) running non-blocking checksums to verify files are not corrupted during transfer.
*   **Clear Progress Feedback**: Real-time speed calculations (MB/s) and visual sync bars during imports.
*   **Post-Sync Cleanups**: Quick actions to purge files from the external card after successful verification, maximizing space for the next shoot.

---

## 🗄️ Local Persistence Design (SQLite / Room Database)

To maintain tracking of already imported files, ShutterSync operates a local **Room Database** (`ShutterSyncDatabase`). This prevents duplicate transfers, maintains an offline-first record of completed backup jobs, and logs valuable file metadata:

### `SyncLog` Schema Metadata
The database stores each media item inside a unified SQLite entity mapping the following attributes:

| Field | Type | Description |
| :--- | :--- | :--- |
| `id` | `Long` (Primary Key) | Auto-generated local database identifier. |
| `fileName` | `String` | Original name of the imported photo/video (e.g., `DSC_1024.ARW`). |
| `fileSize` | `Long` | Size of the asset in bytes (vital for transfer speed metrics). |
| `fileType` | `String` | Type classification (e.g. `RAW`, `JPG`, `MP4`). |
| `status` | `String` | Active transfer status: `PENDING`, `SYNCING`, `COMPLETED`, or `FAILED`. |
| `destination` | `String` | Destination profile used. |
| `speedMbps` | `Float` | Measured throughput in MB/s during the transfer action. |
| `hash100b` | `String` | **Partial Checksum**: A SHA-256 hash of only the first 100 Bytes. This enables extremely fast, head-only integrity scanning. |
| `sha256` | `String` | **Full Checksum**: A SHA-256 hash of the complete file payload to ensure bit-perfect replication. |
| `fileModifiedTime`| `Long` | **File Modified Date Stamp**: Epoch timestamp matching the filesystem metadata of the original file prior to transfer. |
| `timestamp` | `Long` | **Synced Timestamp**: The time when the transfer completed. |

---

## 🎨 Design System & Visual Grammar

The visual shell is crafted strictly around the **Material Design 3 (M3)** guidelines with a striking, high-contrast dark palette tailored for creatives working in low-light environments:

*   **Carbon-Slate Theme**: Rich grey-black base surfaces to prioritize visual color accuracy of camera media.
*   **Action Blue Accent**: Modern electric blue colors signaling action blocks, sync status, and active operations.
*   **Responsive layouts**: Flexible spacing, explicit padding alignments, and elegant Material Ripples across all clickable targets (designed with a minimum 48dp target height for tactile ease on physical devices).

---

## 📄 License & F-Droid Compatibility

ShutterSync is fully committed to open-source ideals and conforms to F-Droid submission requirements:
*   **License**: Licensed under the terms of the **GNU General Public License v3 (GPLv3)**. See the [LICENSE](./LICENSE) file for the full text.
*   **Zero Proprietary Dependencies**: Built entirely using standard, libre, and fully auditable library components suitable for clean F-Droid compilation recipes.

