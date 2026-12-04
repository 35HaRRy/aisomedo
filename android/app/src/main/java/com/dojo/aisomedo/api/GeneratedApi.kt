// GENERATED from backend/openapi.json — do not edit by hand.
// Regenerate: uv run --project backend python backend/scripts/generate_clients.py
package com.dojo.aisomedo.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

object ApiContract {
    const val CONTRACT_VERSION = "0.1.0"
    const val VERSION_HEADER = "X-Android-Version-Code"
}

object UpdatePolicy {
    fun isOutdated(installedVersionCode: Int, minVersionCode: Int): Boolean =
        installedVersionCode < minVersionCode
}

@Serializable
data class AcceptanceIn(
    @SerialName("version") val version: Int? = null,
)

@Serializable
data class AcceptanceOut(
    @SerialName("accepted_at") val acceptedAt: String,
    @SerialName("version") val version: Int,
)

@Serializable
data class ActiveEditorOut(
    @SerialName("content_revision") val contentRevision: Long,
    @SerialName("media") val media: List<EditorMediaOut>,
    @SerialName("montage") val montage: MontageOut,
    @SerialName("package") val `package`: PackageOut,
    @SerialName("render_duration") val renderDuration: Double? = null,
    @SerialName("render_preview_url") val renderPreviewUrl: String? = null,
    @SerialName("render_revision") val renderRevision: String? = null,
    @SerialName("render_stale") val renderStale: Boolean,
    @SerialName("render_status") val renderStatus: String = "missing",
    @SerialName("view_revision") val viewRevision: Long,
)

@Serializable
data class ActivityEventOut(
    @SerialName("action") val action: String,
    @SerialName("actor") val actor: JsonElement,
    @SerialName("details") val details: Map<String, JsonElement>,
    @SerialName("id") val id: Int,
    @SerialName("occurred_at") val occurredAt: String,
)

@Serializable
data class ActivityPageOut(
    @SerialName("events") val events: List<ActivityEventOut>,
    @SerialName("next_cursor") val nextCursor: Int?,
)

@Serializable
data class ApproveIn(
    @SerialName("version") val version: Int,
)

@Serializable
data class AttemptOut(
    @SerialName("candidates") val candidates: List<MetaCandidateOut>,
    @SerialName("id") val id: String,
    @SerialName("status") val status: String,
)

@Serializable
data class BrandingAssetOut(
    @SerialName("asset") val asset: String,
    @SerialName("preview_url") val previewUrl: String,
)

@Serializable
data class BrandingDefaultsOut(
    @SerialName("caption_template") val captionTemplate: String?,
    @SerialName("intro_asset") val introAsset: String?,
    @SerialName("intro_duration") val introDuration: Double?,
    @SerialName("logo_asset") val logoAsset: String?,
    @SerialName("logo_name") val logoName: String? = null,
    @SerialName("logo_updated_at") val logoUpdatedAt: String? = null,
    @SerialName("outro_asset") val outroAsset: String?,
    @SerialName("outro_duration") val outroDuration: Double?,
)

@Serializable
data class ClearPackageIn(
    @SerialName("confirmed") val confirmed: Boolean,
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("expected_package_id") val expectedPackageId: Int,
)

@Serializable
data class ClearPackageOut(
    @SerialName("folder_name") val folderName: String,
    @SerialName("upload_ids") val uploadIds: List<String>,
)

@Serializable
data class ClientOut(
    @SerialName("created_at") val createdAt: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("id") val id: Int,
    @SerialName("kind") val kind: String,
    @SerialName("last_seen_at") val lastSeenAt: String?,
    @SerialName("name") val name: String,
    @SerialName("organization_id") val organizationId: Int,
    @SerialName("revoked_at") val revokedAt: String?,
)

@Serializable
data class ClientRefOut(
    @SerialName("id") val id: Int,
    @SerialName("kind") val kind: String,
    @SerialName("name") val name: String,
)

@Serializable
data class CompatInfo(
    @SerialName("api_version") val apiVersion: String,
    @SerialName("android_min_version_code") val androidMinVersionCode: Int,
    @SerialName("android_current_version_code") val androidCurrentVersionCode: Int,
    @SerialName("update_url") val updateUrl: String,
)

@Serializable
data class CompletedMediaOut(
    @SerialName("artifacts") val artifacts: List<PackageArtifactOut>,
    @SerialName("content_type") val contentType: String,
    @SerialName("effective_duration") val effectiveDuration: Double? = null,
    @SerialName("filename") val filename: String,
    @SerialName("media_id") val mediaId: String,
    @SerialName("preview_url") val previewUrl: String?,
    @SerialName("processed") val processed: ProcessedMetadataOut,
    @SerialName("removed_position") val removedPosition: Int? = null,
    @SerialName("size_bytes") val sizeBytes: Long,
    @SerialName("status") val status: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("uploaded_at") val uploadedAt: String,
)

@Serializable
data class CompletedPackageOut(
    @SerialName("artifacts") val artifacts: List<PackageArtifactOut>,
    @SerialName("caption") val caption: String?,
    @SerialName("folder_name") val folderName: String,
    @SerialName("media") val media: List<CompletedMediaOut>,
    @SerialName("order") val order: List<String>,
    @SerialName("render_revision") val renderRevision: String?,
)

@Serializable
data class ConsentOut(
    @SerialName("accepted_at") val acceptedAt: String?,
    @SerialName("text") val text: String,
    @SerialName("version") val version: Int,
)

@Serializable
data class DashboardActionOut(
    @SerialName("due_at") val dueAt: String,
    @SerialName("occurrence_id") val occurrenceId: Int,
    @SerialName("package_folder") val packageFolder: String?,
    @SerialName("review_id") val reviewId: Int?,
    @SerialName("review_status") val reviewStatus: String? = null,
    @SerialName("state") val state: String,
    @SerialName("version") val version: Int?,
)

@Serializable
data class DashboardInstagramOut(
    @SerialName("health") val health: String,
    @SerialName("username") val username: String? = null,
)

@Serializable
data class DashboardOut(
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("instagram") val instagram: DashboardInstagramOut,
    @SerialName("manual_review_allowed") val manualReviewAllowed: Boolean = true,
    @SerialName("next_slot") val nextSlot: DashboardSlotOut?,
    @SerialName("next_slots") val nextSlots: List<DashboardSlotOut>? = null,
    @SerialName("package") val `package`: PackageOut?,
    @SerialName("pending_actions") val pendingActions: List<DashboardActionOut>,
    @SerialName("plan") val plan: PlanOut,
    @SerialName("worker") val worker: DashboardWorkerOut,
)

@Serializable
data class DashboardSlotOut(
    @SerialName("due_at") val dueAt: String,
    @SerialName("kind") val kind: String,
    @SerialName("occurrence_id") val occurrenceId: Int? = null,
)

@Serializable
data class DashboardWorkerOut(
    @SerialName("phase") val phase: String?,
    @SerialName("status") val status: String,
)

@Serializable
data class EditConflictOut(
    @SerialName("code") val code: String,
    @SerialName("conflicts") val conflicts: List<GroupConflictOut>,
    @SerialName("content_revision") val contentRevision: Long,
)

@Serializable
data class EditorMediaOut(
    @SerialName("artifacts") val artifacts: List<PackageArtifactOut>,
    @SerialName("content_type") val contentType: String,
    @SerialName("effective_duration") val effectiveDuration: Double?,
    @SerialName("filename") val filename: String,
    @SerialName("is_video") val isVideo: Boolean,
    @SerialName("media_id") val mediaId: String,
    @SerialName("original_url") val originalUrl: String? = null,
    @SerialName("preview_url") val previewUrl: String?,
    @SerialName("processed") val processed: ProcessedMetadataOut,
    @SerialName("removed_position") val removedPosition: Int? = null,
    @SerialName("section_preview") val sectionPreview: SectionPreviewOut? = null,
    @SerialName("size_bytes") val sizeBytes: Long,
    @SerialName("source_duration") val sourceDuration: Double?,
    @SerialName("status") val status: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("uploaded_at") val uploadedAt: String,
)

@Serializable
data class EmptyRescheduleIn(
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("new_due_at") val newDueAt: String,
)

@Serializable
data class EmptySkipIn(
    @SerialName("confirmed") val confirmed: Boolean = false,
    @SerialName("expected_folder_name") val expectedFolderName: String,
)

@Serializable
data class GroupConflictOut(
    @SerialName("current") val current: Map<String, JsonElement>,
    @SerialName("key") val key: String,
)

@Serializable
data class GroupEditIn(
    @SerialName("base") val base: Map<String, JsonElement>,
    @SerialName("key") val key: String,
    @SerialName("proposed") val proposed: Map<String, JsonElement>,
)

@Serializable
data class MetaCandidateOut(
    @SerialName("ig_user_id") val igUserId: String,
    @SerialName("ig_username") val igUsername: String,
    @SerialName("page_id") val pageId: String? = null,
    @SerialName("page_name") val pageName: String? = null,
)

@Serializable
data class MontageClipOut(
    @SerialName("content_type") val contentType: String,
    @SerialName("effective_duration") val effectiveDuration: Double,
    @SerialName("filename") val filename: String,
    @SerialName("is_video") val isVideo: Boolean,
    @SerialName("media_id") val mediaId: String,
    @SerialName("source_duration") val sourceDuration: Double?,
)

@Serializable
data class MontageOut(
    @SerialName("card_duration") val cardDuration: Double,
    @SerialName("clips") val clips: List<MontageClipOut>,
    @SerialName("combined_duration") val combinedDuration: Double,
    @SerialName("duration_complete") val durationComplete: Boolean,
    @SerialName("max_duration_seconds") val maxDurationSeconds: Double,
    @SerialName("order") val order: List<String>,
    @SerialName("over_limit") val overLimit: Boolean,
    @SerialName("required_action") val requiredAction: String?,
    @SerialName("selections") val selections: Map<String, List<VideoRangeOut>>,
    @SerialName("trims") val trims: Map<String, VideoRangeOut>,
)

@Serializable
data class OccurrenceDecisionOut(
    @SerialName("new_due_at") val newDueAt: String?,
    @SerialName("next_regular_at") val nextRegularAt: String?,
    @SerialName("occurrence_id") val occurrenceId: Int,
    @SerialName("oneoff_occurrence_id") val oneoffOccurrenceId: Int?,
    @SerialName("package_folder") val packageFolder: String,
    @SerialName("status") val status: String,
)

@Serializable
data class OneoffDateIn(
    @SerialName("expected_due_at") val expectedDueAt: String,
    @SerialName("new_due_at") val newDueAt: String,
)

@Serializable
data class OneoffDecisionIn(
    @SerialName("action") val action: String,
    @SerialName("confirmed") val confirmed: Boolean = false,
    @SerialName("expected_due_at") val expectedDueAt: String,
)

@Serializable
data class OneoffDecisionOut(
    @SerialName("due_at") val dueAt: String,
    @SerialName("occurrence_id") val occurrenceId: Int,
    @SerialName("package_folder") val packageFolder: String?,
    @SerialName("status") val status: String,
)

@Serializable
data class OrderIn(
    @SerialName("expected_folder_name") val expectedFolderName: String? = null,
    @SerialName("order") val order: List<String>,
)

@Serializable
data class PackageArtifactOut(
    @SerialName("artifact_ref") val artifactRef: String,
    @SerialName("available") val available: Boolean,
    @SerialName("content_type") val contentType: String,
    @SerialName("filename") val filename: String,
    @SerialName("kind") val kind: String,
    @SerialName("preview_url") val previewUrl: String?,
    @SerialName("url") val url: String?,
)

@Serializable
data class PackageEditIn(
    @SerialName("base_content_revision") val baseContentRevision: Long,
    @SerialName("changes") val changes: List<GroupEditIn>,
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("expected_package_id") val expectedPackageId: Int,
)

@Serializable
data class PackageOut(
    @SerialName("created_at") val createdAt: String,
    @SerialName("folder_name") val folderName: String,
    @SerialName("id") val id: Int,
    @SerialName("status") val status: String,
)

@Serializable
data class PairingOut(
    @SerialName("client_id") val clientId: Int,
    @SerialName("kind") val kind: String,
    @SerialName("token") val token: String? = null,
)

@Serializable
data class PlanIn(
    @SerialName("anchor_date") val anchorDate: String? = null,
    @SerialName("anchor_time") val anchorTime: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
)

@Serializable
data class PlanOut(
    @SerialName("anchor_date") val anchorDate: String?,
    @SerialName("anchor_time") val anchorTime: String?,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("timezone") val timezone: String,
)

@Serializable
data class ProcessedMetadataOut(
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("dimensions") val dimensions: List<Int>? = null,
    @SerialName("duration") val duration: Double? = null,
    @SerialName("path") val path: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
)

@Serializable
data class PushTokenIn(
    @SerialName("token") val token: String,
)

@Serializable
data class ReminderPolicyIn(
    @SerialName("delivery_end") val deliveryEnd: String,
    @SerialName("delivery_start") val deliveryStart: String,
    @SerialName("interval_minutes") val intervalMinutes: Int,
    @SerialName("timezone") val timezone: String = "Europe/Istanbul",
)

@Serializable
data class ReminderPolicyOut(
    @SerialName("delivery_end") val deliveryEnd: String,
    @SerialName("delivery_start") val deliveryStart: String,
    @SerialName("interval_minutes") val intervalMinutes: Int,
    @SerialName("timezone") val timezone: String,
)

@Serializable
data class RenderIn(
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("retry") val retry: Boolean = false,
)

@Serializable
data class RenderOut(
    @SerialName("render_revision") val renderRevision: String,
    @SerialName("stale") val stale: Boolean,
)

@Serializable
data class RescheduleIn(
    @SerialName("new_due_at") val newDueAt: String,
    @SerialName("version") val version: Int,
)

@Serializable
data class ResolveConflictIn(
    @SerialName("apply_to_all") val applyToAll: Boolean = false,
    @SerialName("confirmed_overwrite") val confirmedOverwrite: Boolean = false,
    @SerialName("decision") val decision: String,
    @SerialName("target_media_id") val targetMediaId: String? = null,
)

@Serializable
data class ReviewDetailOut(
    @SerialName("next_regular_at") val nextRegularAt: String?,
    @SerialName("preview_url") val previewUrl: String?,
    @SerialName("render_ready") val renderReady: Boolean,
    @SerialName("review") val review: ReviewOut,
)

@Serializable
data class ReviewOut(
    @SerialName("caption") val caption: String?,
    @SerialName("created_at") val createdAt: String,
    @SerialName("id") val id: Int,
    @SerialName("instagram_fail_message") val instagramFailMessage: String? = null,
    @SerialName("occurrence_id") val occurrenceId: Int,
    @SerialName("package_folder") val packageFolder: String,
    @SerialName("revision_digest") val revisionDigest: String,
    @SerialName("status") val status: String,
    @SerialName("version") val version: Int,
)

@Serializable
data class SectionPreviewOut(
    @SerialName("duration") val duration: Double? = null,
    @SerialName("generation") val generation: String? = null,
    @SerialName("status") val status: String = "missing",
    @SerialName("url") val url: String? = null,
)

@Serializable
data class SectionPreviewRetryIn(
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("expected_generation") val expectedGeneration: String,
    @SerialName("expected_package_id") val expectedPackageId: Int,
)

@Serializable
data class SelectIn(
    @SerialName("ig_user_id") val igUserId: String,
)

@Serializable
data class SelectionIn(
    @SerialName("expected_folder_name") val expectedFolderName: String,
    @SerialName("photo_durations") val photoDurations: Map<String, Double>? = null,
    @SerialName("selections") val selections: Map<String, List<VideoRangeOut>>,
)

@Serializable
data class SetupItemOut(
    @SerialName("complete") val complete: Boolean,
    @SerialName("key") val key: String,
    @SerialName("label") val label: String,
    @SerialName("required") val required: Boolean = true,
)

@Serializable
data class SetupOut(
    @SerialName("checklist") val checklist: List<SetupItemOut>,
    @SerialName("ready") val ready: Boolean,
)

@Serializable
data class SkipIn(
    @SerialName("confirmed") val confirmed: Boolean = false,
    @SerialName("version") val version: Int,
)

@Serializable
data class StartIn(
    @SerialName("return_uri") val returnUri: String? = null,
)

@Serializable
data class StartOut(
    @SerialName("attempt_id") val attemptId: String,
    @SerialName("auth_url") val authUrl: String,
)

@Serializable
data class StatusOut(
    @SerialName("connection_type") val connectionType: String = "facebook_login",
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("health") val health: String,
    @SerialName("ig_user_id") val igUserId: String? = null,
    @SerialName("ig_username") val igUsername: String? = null,
    @SerialName("last_checked_at") val lastCheckedAt: String? = null,
    @SerialName("last_error") val lastError: String? = null,
    @SerialName("last_refreshed_at") val lastRefreshedAt: String? = null,
    @SerialName("page_id") val pageId: String? = null,
    @SerialName("page_name") val pageName: String? = null,
)

@Serializable
data class UploadInitIn(
    @SerialName("content_type") val contentType: String,
    @SerialName("declared_size_bytes") val declaredSizeBytes: Long,
    @SerialName("expected_package_id") val expectedPackageId: Int? = null,
    @SerialName("filename") val filename: String,
)

@Serializable
data class UploadLimitsOut(
    @SerialName("active_package_id") val activePackageId: Int? = null,
    @SerialName("max_file_bytes") val maxFileBytes: Long,
    @SerialName("max_package_bytes") val maxPackageBytes: Long,
)

@Serializable
data class UploadOut(
    @SerialName("conflicts") val conflicts: List<Map<String, JsonElement>> = emptyList(),
    @SerialName("declared_size_bytes") val declaredSizeBytes: Long,
    @SerialName("error_reason") val errorReason: String? = null,
    @SerialName("package_id") val packageId: Int? = null,
    @SerialName("received_bytes") val receivedBytes: Long,
    @SerialName("received_ranges") val receivedRanges: List<List<Long>>,
    @SerialName("status") val status: String,
    @SerialName("upload_id") val uploadId: String,
)

@Serializable
data class ValidateIn(
    @SerialName("code") val code: String,
    @SerialName("kind") val kind: String,
    @SerialName("name") val name: String,
)

@Serializable
data class VideoRangeOut(
    @SerialName("end") val end: Double,
    @SerialName("start") val start: Double,
)
