from __future__ import annotations

from datetime import date, datetime, time

from dojo import (
    BrandingAssetNotFound,
    BrandingAssets,
    BrandingConfig,
    BrandingInvalid,
    Client,
    DojoPublishing,
    ManualPublishConflict,
    PlanInvalid,
    ReminderPolicy,
    ReminderPolicyInvalid,
    SchedulePlan,
)
from fastapi import APIRouter, Depends, HTTPException, Request, Response
from pydantic import BaseModel, ConfigDict, Field, field_validator

from backend.deps import get_current_client
from backend.snapshots import versioned_snapshot


def get_publishing(request: Request) -> DojoPublishing:
    from backend.organizations import get_organization_services

    return get_organization_services(request).publishing


class BrandingDefaultsIn(BaseModel):
    logo_asset: str | None = None
    intro_asset: str | None = None
    intro_duration: float | None = Field(default=None, gt=0, multiple_of=1, strict=True)
    outro_asset: str | None = None
    outro_duration: float | None = Field(default=None, gt=0, multiple_of=1, strict=True)
    caption_template: str | None = None

    @field_validator("logo_asset", "intro_asset", "outro_asset")
    @classmethod
    def workspace_asset(cls, value: str | None) -> str | None:
        from dojo.branding_assets import validate_asset_reference

        return validate_asset_reference(value)

    @field_validator("logo_asset")
    @classmethod
    def image_logo(cls, value: str | None) -> str | None:
        if value and value.rsplit(".", 1)[-1].lower() in {"mp4", "mov", "webm", "mkv", "avi"}:
            raise ValueError("logo must be a PNG or JPEG image")
        return value


class BrandingDefaultsOut(BaseModel):
    logo_asset: str | None
    intro_asset: str | None
    intro_duration: float | None
    outro_asset: str | None
    outro_duration: float | None
    caption_template: str | None
    logo_name: str | None = None
    logo_updated_at: datetime | None = None


class BrandingPatchIn(BrandingDefaultsIn):
    model_config = ConfigDict(extra="forbid", strict=True)


class PlanIn(BaseModel):
    anchor_date: date | None = None
    anchor_time: time | None = None
    enabled: bool = True


class PlanOut(BaseModel):
    anchor_date: str | None
    anchor_time: str | None
    enabled: bool
    timezone: str


class OccurrenceOut(BaseModel):
    id: int
    kind: str
    due_at: str
    status: str


class ReminderPolicyIn(BaseModel):
    interval_minutes: int
    delivery_start: time
    delivery_end: time
    timezone: str = "Europe/Istanbul"


class ReminderPolicyOut(BaseModel):
    interval_minutes: int
    delivery_start: str
    delivery_end: str
    timezone: str


def _branding_out(publishing: DojoPublishing, config: BrandingConfig) -> BrandingDefaultsOut:
    described = BrandingAssets(publishing.media_root).describe(config.logo_asset)
    name, updated = described if described else (None, None)
    return BrandingDefaultsOut(**config.to_dict(), logo_name=name, logo_updated_at=updated)


router = APIRouter(prefix="/api/settings", tags=["settings"])


@router.get("/branding", response_model=BrandingDefaultsOut)
@versioned_snapshot("settings")
def get_branding_defaults(
    request: Request, response: Response,
    _client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> BrandingDefaultsOut:
    return _branding_out(publishing, publishing.get_branding_defaults())


@router.put("/branding", response_model=BrandingDefaultsOut)
def set_branding_defaults(
    body: BrandingDefaultsIn,
    client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> BrandingDefaultsOut:
    config = publishing.set_branding_defaults(
        BrandingConfig(**body.model_dump()), requester=str(client.id),
        apply_to_draft=True,
    )
    return _branding_out(publishing, config)


@router.patch("/branding", response_model=BrandingDefaultsOut)
def patch_branding_defaults(
    body: BrandingPatchIn,
    client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> BrandingDefaultsOut:
    changes = body.model_dump(exclude_unset=True)
    assets = BrandingAssets(publishing.media_root)
    for key in ("logo_asset", "intro_asset", "outro_asset"):
        value = changes.get(key)
        if value is not None:
            if not isinstance(value, str) or not value.startswith("branding/assets/"):
                raise HTTPException(status_code=422, detail="upload a branding image first")
            try:
                path = assets.resolve(value.removeprefix("branding/assets/"))
                if key == "logo_asset" and path.suffix not in {".png", ".jpg"}:
                    raise HTTPException(status_code=422, detail="logo must be a PNG or JPEG image")
            except BrandingAssetNotFound as exc:
                raise HTTPException(status_code=422, detail="branding image not found") from exc
    try:
        result = publishing.patch_branding_defaults(
            changes, requester=str(client.id), apply_to_draft=True,
        )
    except BrandingInvalid as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return _branding_out(publishing, result)


@router.get("/plan", response_model=PlanOut)
@versioned_snapshot("settings")
def get_plan(
    request: Request, response: Response,
    _client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> PlanOut:
    return PlanOut(**publishing.get_plan().to_dict())


@router.put("/plan", response_model=PlanOut)
def set_plan(
    body: PlanIn,
    client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> PlanOut:
    plan = SchedulePlan(
        anchor_date=body.anchor_date,
        anchor_time=body.anchor_time,
        enabled=body.enabled,
    )
    try:
        updated = publishing.set_plan(plan, requester=str(client.id))
    except PlanInvalid as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return PlanOut(**updated.to_dict())


@router.post("/manual-publish", response_model=OccurrenceOut)
def manual_publish(
    client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> OccurrenceOut:
    try:
        occurrence = publishing.manual_publish(requester=str(client.id))
    except ManualPublishConflict as exc:
        raise HTTPException(status_code=409, detail=str(exc)) from exc
    return OccurrenceOut(
        id=occurrence.id,
        kind=occurrence.kind,
        due_at=occurrence.due_at.isoformat(),
        status=occurrence.status,
    )


@router.get("/reminders", response_model=ReminderPolicyOut)
@versioned_snapshot("settings")
def get_reminders(
    request: Request, response: Response,
    _client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> ReminderPolicyOut:
    policy = publishing.get_reminder_policy()
    return ReminderPolicyOut(
        interval_minutes=policy.interval_minutes,
        delivery_start=policy.delivery_start.isoformat(),
        delivery_end=policy.delivery_end.isoformat(),
        timezone=policy.timezone,
    )


@router.put("/reminders", response_model=ReminderPolicyOut)
def set_reminders(
    body: ReminderPolicyIn,
    client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> ReminderPolicyOut:
    policy = ReminderPolicy(
        interval_minutes=body.interval_minutes,
        delivery_start=body.delivery_start,
        delivery_end=body.delivery_end,
        timezone=body.timezone,
    )
    try:
        updated = publishing.set_reminder_policy(policy, requester=str(client.id))
    except ReminderPolicyInvalid as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return ReminderPolicyOut(
        interval_minutes=updated.interval_minutes,
        delivery_start=updated.delivery_start.isoformat(),
        delivery_end=updated.delivery_end.isoformat(),
        timezone=updated.timezone,
    )
