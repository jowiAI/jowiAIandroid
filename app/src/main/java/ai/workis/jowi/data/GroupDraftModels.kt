package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

// A seller proposes the missing group (ledger 177; Django docs/ios_notes/2026-12-17_grup_onerisi.md,
// services/group_draft.py, api/v1/workis/groups_api.py `_drafts`, views.py `seller_catalog_product_group_draft`).
// The proposal is a NAME on the product, never a group: the product sits in Genel until somebody who may
// open groups decides. Every field nullable with a default; ids through FlexString.

/** An existing group a proposed name is, or looks like (`similar[]` of a draft, `groups[]` of a 409). */
@Serializable
data class GroupLike(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val sector: String? = null,
    val parent: String? = null,
) {
    /** "Sector › Parent" — the parts that are not empty. */
    val place: String get() = listOfNotNull(sector, parent).filter { it.isNotEmpty() }.joinToString(" › ")
}

/** One proposed name, one row (the plural and the possessive fold together on the server).
 *  `canSettle` = this seat decides it; else the coordinator does. */
@Serializable
data class GroupDraft(
    val key: String? = null,
    val name: String? = null,
    val names: List<String>? = null,
    @Serializable(with = FlexInt::class) val productCount: Int? = null,
    val sellers: List<String>? = null,
    val headings: List<String>? = null,
    val examples: List<String>? = null,
    @Serializable(with = FlexString::class) val homeSectorId: String? = null,
    val homeSector: String? = null,
    val similar: List<GroupLike>? = null,
    @Serializable(with = FlexBool::class) val canSettle: Boolean? = null,
)

/** `GET console/groups/drafts/` and `POST console/groups/drafts/settle/` → `{success, drafts, message?, group?}`. */
@Serializable
data class GroupDraftsReply(
    val success: Boolean? = null,
    val drafts: List<GroupDraft>? = null,
    val message: String? = null,
    val error: String? = null,
)

/** One of Jowi's NEW names (`group-suggestions/?new=1`): a group Jowi would open. */
@Serializable
data class NewGroupName(val name: String? = null, val why: String? = null)

@Serializable
data class NewGroupNames(val success: Boolean? = null, val newNames: List<NewGroupName>? = null)

/** What a proposal is about: a family under review (the cell door), or a live product (its own door). */
sealed interface GroupSubject {
    data class Family(val id: String) : GroupSubject
    data class Product(val id: String) : GroupSubject
}

/** The answer to a proposal. `Refused.similar` = the seller may still say "mine is different" (`sure: true`);
 *  a name that IS a group (`group_exists`) is chosen, never proposed again. */
sealed interface GroupProposeReply {
    data object Sent : GroupProposeReply
    data class Refused(val sentence: String, val similar: Boolean, val groups: List<GroupLike>) : GroupProposeReply
}

/** A refusal's body (read once) → the card's rows: `groups` as sent, ids not empty. */
fun groupProposeRefusal(sentence: String, code: String?, body: JsonObject?): GroupProposeReply.Refused {
    val rows = (body?.get("groups") as? JsonArray).orEmpty().mapNotNull { e ->
        runCatching { WorkisJson.decodeFromJsonElement(GroupLike.serializer(), e) }.getOrNull()
            ?.takeIf { !it.id.isNullOrEmpty() && !it.name.isNullOrEmpty() }
    }
    return GroupProposeReply.Refused(sentence, code == "group_similar", rows)
}
