"""Short link redirects for SMS and notifications."""
from fastapi import APIRouter, HTTPException
from fastapi.responses import HTMLResponse, RedirectResponse
from sqlalchemy.orm import Session
from fastapi import Depends

from app import deps
from app.models.job import Job
from app.models.user import User

router = APIRouter(tags=["links"])


@router.get("/j/{job_id}")
def job_link(job_id: str, db: Session = Depends(deps.get_db_session)):
    """
    Short link for jobs. Redirects to app via intent URL.

    On Android: Opens the Hubi app to the job detail
    On other devices: Shows a simple page with app download links
    """
    # Look up job by public_id
    job = db.query(Job).filter(Job.public_id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    # Return HTML that tries to open app, falls back to web
    html = f"""
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Hubi - Fungua Kazi</title>
        <style>
            body {{ font-family: -apple-system, sans-serif; text-align: center; padding: 40px 20px; background: #f5f5f5; }}
            .card {{ background: white; border-radius: 12px; padding: 30px; max-width: 400px; margin: 0 auto; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }}
            h1 {{ color: #FF6B00; margin-bottom: 10px; }}
            p {{ color: #666; margin-bottom: 20px; }}
            .btn {{ display: inline-block; background: #FF6B00; color: white; padding: 15px 30px; border-radius: 8px; text-decoration: none; font-weight: bold; }}
            .btn:hover {{ background: #e55a00; }}
            .small {{ font-size: 12px; color: #999; margin-top: 20px; }}
        </style>
        <script>
            // Try to open app immediately
            window.location.href = "hubi://job/{job_id}";

            // Fallback: if app doesn't open after 2 seconds, show the page
            setTimeout(function() {{
                document.getElementById('fallback').style.display = 'block';
            }}, 2000);
        </script>
    </head>
    <body>
        <div class="card" id="fallback" style="display: none;">
            <h1>Hubi</h1>
            <p>Kazi: <strong>{job.title}</strong></p>
            <p>Fungua app ya Hubi kuona maelezo zaidi.</p>
            <a href="hubi://job/{job_id}" class="btn">Fungua Hubi App</a>
            <p class="small">Huna app? <a href="https://play.google.com/store/apps/details?id=com.africapoa.hubi">Pakua hapa</a></p>
        </div>
    </body>
    </html>
    """
    return HTMLResponse(content=html)


@router.get("/p/{provider_id}")
def provider_link(provider_id: str, db: Session = Depends(deps.get_db_session)):
    """Short link for provider profiles."""
    provider = db.query(User).filter(User.public_id == provider_id).first()
    if not provider:
        raise HTTPException(status_code=404, detail="Provider not found")

    html = f"""
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Hubi - {provider.name}</title>
        <style>
            body {{ font-family: -apple-system, sans-serif; text-align: center; padding: 40px 20px; background: #f5f5f5; }}
            .card {{ background: white; border-radius: 12px; padding: 30px; max-width: 400px; margin: 0 auto; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }}
            h1 {{ color: #FF6B00; margin-bottom: 10px; }}
            p {{ color: #666; margin-bottom: 20px; }}
            .btn {{ display: inline-block; background: #FF6B00; color: white; padding: 15px 30px; border-radius: 8px; text-decoration: none; font-weight: bold; }}
            .small {{ font-size: 12px; color: #999; margin-top: 20px; }}
        </style>
        <script>
            window.location.href = "hubi://provider/{provider_id}";
            setTimeout(function() {{
                document.getElementById('fallback').style.display = 'block';
            }}, 2000);
        </script>
    </head>
    <body>
        <div class="card" id="fallback" style="display: none;">
            <h1>Hubi</h1>
            <p>Mtoa Huduma: <strong>{provider.name}</strong></p>
            <p>Fungua app ya Hubi kuona maelezo zaidi.</p>
            <a href="hubi://provider/{provider_id}" class="btn">Fungua Hubi App</a>
            <p class="small">Huna app? <a href="https://play.google.com/store/apps/details?id=com.africapoa.hubi">Pakua hapa</a></p>
        </div>
    </body>
    </html>
    """
    return HTMLResponse(content=html)
