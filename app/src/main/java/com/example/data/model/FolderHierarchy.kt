package com.example.data.model

data class FlatFolderEntry(
    val folder: CustomFolder,
    val depth: Int,
    val pathLabel: String,
)

/**
 * Pure helpers for nested collection folders and multi-folder dhikr membership.
 * All graph traversals include cycle guards so corrupted/legacy maps can never loop infinitely.
 */
object FolderHierarchy {

    fun folderKey(folderId: Long): String = folderId.toString()

    fun orderKeyForFolder(folderId: Long): String = "folder_$folderId"

    fun parentIdOf(folder: CustomFolder, validIds: Set<Long>): Long? {
        val pid = folder.parentFolderId ?: return null
        return if (pid != folder.id && pid in validIds) pid else null
    }

    fun childFoldersOf(parentFolderId: Long?, folders: List<CustomFolder>): List<CustomFolder> {
        val validIds = folders.map { it.id }.toSet()
        return folders.filter { parentIdOf(it, validIds) == parentFolderId }
    }

    fun descendantIds(folderId: Long, folders: List<CustomFolder>): Set<Long> {
        val validIds = folders.map { it.id }.toSet()
        val childrenByParent = folders.groupBy { parentIdOf(it, validIds) }
        val result = linkedSetOf<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val children = childrenByParent[current].orEmpty()
            for (child in children) {
                if (child.id != folderId && result.add(child.id)) {
                    queue.add(child.id)
                }
            }
        }
        return result
    }

    fun wouldCreateCycle(
        folderId: Long,
        candidateParentId: Long?,
        folders: List<CustomFolder>,
    ): Boolean {
        if (candidateParentId == null) return false
        if (candidateParentId == folderId) return true
        return candidateParentId in descendantIds(folderId, folders)
    }

    fun breadcrumb(folderId: Long, folders: List<CustomFolder>): List<CustomFolder> {
        val byId = folders.associateBy { it.id }
        val chain = mutableListOf<CustomFolder>()
        val visited = hashSetOf<Long>()
        var current = byId[folderId]
        while (current != null && visited.add(current.id)) {
            chain.add(current)
            val pid = current.parentFolderId
            current = if (pid != null) byId[pid] else null
        }
        return chain.asReversed()
    }

    fun pathLabel(folderId: Long, folders: List<CustomFolder>): String {
        val chain = breadcrumb(folderId, folders)
        return chain.joinToString(" / ") { it.name }
    }

    /**
     * Depth-first flattened folder tree suitable for parent pickers and multi-folder assignment dialogs.
     * When [excludeSubtreeOfId] is provided, that folder and all of its descendants are omitted.
     */
    fun flattenTree(
        folders: List<CustomFolder>,
        excludeSubtreeOfId: Long? = null,
    ): List<FlatFolderEntry> {
        val excluded = if (excludeSubtreeOfId != null) {
            descendantIds(excludeSubtreeOfId, folders) + excludeSubtreeOfId
        } else {
            emptySet()
        }
        val filtered = folders.filter { it.id !in excluded }
        val validIds = filtered.map { it.id }.toSet()
        val childrenByParent = filtered.groupBy { parentIdOf(it, validIds) }
        val visited = hashSetOf<Long>()
        val out = mutableListOf<FlatFolderEntry>()

        fun visit(folder: CustomFolder, depth: Int, parentPath: String) {
            if (!visited.add(folder.id)) return
            val path = if (parentPath.isEmpty()) folder.name else "$parentPath / ${folder.name}"
            out.add(FlatFolderEntry(folder = folder, depth = depth, pathLabel = path))
            childrenByParent[folder.id].orEmpty().forEach { child ->
                visit(child, depth + 1, path)
            }
        }

        childrenByParent[null].orEmpty().forEach { root ->
            visit(root, 0, "")
        }
        // Any orphaned node due to an unexpected cycle is still surfaced safely at depth 0.
        filtered.forEach { folder ->
            if (folder.id !in visited) {
                visit(folder, 0, "")
            }
        }
        return out
    }

    fun effectiveFolderIdsForDhikr(
        dhikrId: String,
        legacyFolderId: Long?,
        validFolderIds: Set<Long>,
        folderDhikrIdsMap: Map<String, List<String>>,
    ): Set<Long> {
        val result = linkedSetOf<Long>()
        if (legacyFolderId != null && legacyFolderId in validFolderIds) {
            result.add(legacyFolderId)
        }
        folderDhikrIdsMap.forEach { (key, ids) ->
            val fid = key.toLongOrNull() ?: return@forEach
            if (fid in validFolderIds && dhikrId in ids) {
                result.add(fid)
            }
        }
        return result
    }

    fun effectiveDhikrIdsForFolder(
        folderId: Long,
        customDhikrs: List<DhikrItem>,
        folderDhikrIdsMap: Map<String, List<String>>,
    ): List<String> {
        val explicit = folderDhikrIdsMap[folderKey(folderId)].orEmpty()
        val legacyCustoms = customDhikrs
            .filter { it.folderId == folderId }
            .map { it.id }
        return (explicit + legacyCustoms).filter { it.isNotBlank() }.distinct()
    }

    fun reParentMapOnDelete(
        deletedFolderId: Long,
        currentParentMap: Map<Long, Long>,
    ): Map<Long, Long> {
        val grandParentId = currentParentMap[deletedFolderId]
        val next = linkedMapOf<Long, Long>()
        currentParentMap.forEach { (childId, parentId) ->
            if (childId == deletedFolderId) return@forEach
            if (parentId == deletedFolderId) {
                if (grandParentId != null && grandParentId != childId) {
                    next[childId] = grandParentId
                }
            } else {
                next[childId] = parentId
            }
        }
        return next
    }
}
