from dojo import (
    BrandingAssetInvalid,
    BrandingAssetNotFound,
    BrandingAssets,
    BrandingAssetTooLarge,
    Client,
    DojoPublishing,
)
from dojo.branding_assets import MAX_BRANDING_BYTES
from fastapi import APIRouter, Depends, HTTPException, Query, Request
from fastapi.responses import FileResponse
from pydantic import BaseModel
from starlette.concurrency import run_in_threadpool

from backend.deps import get_current_client
from backend.routes.settings import get_publishing


class BrandingAssetOut(BaseModel):
    asset: str
    preview_url: str


router = APIRouter(prefix="/api/settings/branding/assets", tags=["branding assets"])


@router.post(
    "",
    response_model=BrandingAssetOut,
    status_code=201,
    openapi_extra={
        "requestBody": {
            "required": True,
            "content": {
                "application/octet-stream": {"schema": {"type": "string", "format": "binary"}}
            },
        }
    },
)
async def upload_branding_image(
    request: Request,
    name: str | None = Query(default=None),
    _client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> BrandingAssetOut:
    if name is not None:
        if any(ord(c) < 32 or ord(c) == 127 for c in name):
            raise HTTPException(status_code=422, detail="invalid file name")
        name = name.replace("\\", "/").rsplit("/", 1)[-1].strip()[:255] or None
    data = bytearray()
    async for chunk in request.stream():
        if len(data) + len(chunk) > MAX_BRANDING_BYTES:
            raise HTTPException(status_code=413, detail="branding media exceeds 10 MiB")
        data.extend(chunk)
    try:
        asset = await run_in_threadpool(
            BrandingAssets(publishing.media_root).save_media, bytes(data)
        )
    except BrandingAssetTooLarge as exc:
        raise HTTPException(status_code=413, detail=str(exc)) from exc
    except BrandingAssetInvalid as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    if name:
        try:
            await run_in_threadpool(
                BrandingAssets(publishing.media_root).save_name, asset.asset_id, name
            )
        except OSError:
            pass  # The name is cosmetic; the asset is already saved, so the upload still succeeds.
    return BrandingAssetOut(
        asset=asset.reference, preview_url=f"/api/settings/branding/assets/{asset.asset_id}"
    )


@router.get("/{asset_id}", response_class=FileResponse)
def preview_branding_image(
    asset_id: str,
    _client: Client = Depends(get_current_client),
    publishing: DojoPublishing = Depends(get_publishing),
) -> FileResponse:
    try:
        path = BrandingAssets(publishing.media_root).resolve(asset_id)
    except BrandingAssetNotFound as exc:
        raise HTTPException(status_code=404, detail="branding asset not found") from exc
    return FileResponse(
        path,
        media_type={".png": "image/png", ".jpg": "image/jpeg", ".mp4": "video/mp4",
                    ".mov": "video/quicktime", ".webm": "video/webm", ".mkv": "video/x-matroska",
                    ".avi": "video/x-msvideo"}[path.suffix],
        headers={"Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"},
    )
