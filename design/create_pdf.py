#!/usr/bin/env python3
"""
Create a single PDF document from all wireframe images.
Each wireframe will be on a separate page.
"""

from PIL import Image
import os

def create_wireframes_pdf():
    """Combine all wireframe PNGs into a single PDF"""

    # Define wireframe files in order
    wireframe_files = [
        'wireframes/01_discover_improved.png',
        'wireframes/02_map_improved.png',
        'wireframes/03_booking_improved.png',
        'wireframes/04_job_status_timeline.png',
        'wireframes/05_filter_modal.png',
        'wireframes/06_profile_screen.png',
        'wireframes/07_my_bookings.png',
    ]

    # Check if all files exist
    images = []
    for filepath in wireframe_files:
        if not os.path.exists(filepath):
            print(f"❌ File not found: {filepath}")
            return False

        # Open and convert to RGB (PDF doesn't support RGBA)
        img = Image.open(filepath)
        if img.mode == 'RGBA':
            # Create white background
            background = Image.new('RGB', img.size, (255, 255, 255))
            background.paste(img, mask=img.split()[3])  # Use alpha channel as mask
            img = background
        elif img.mode != 'RGB':
            img = img.convert('RGB')

        images.append(img)
        print(f"✓ Loaded: {filepath}")

    # Save as PDF
    output_path = 'Hubi_Wireframes.pdf'

    if images:
        # First image is the base, rest are appended
        images[0].save(
            output_path,
            save_all=True,
            append_images=images[1:],
            resolution=150.0,
            quality=95,
            optimize=False
        )
        print(f"\n✅ PDF created successfully!")
        print(f"📄 File: {output_path}")

        # Get file size
        size_bytes = os.path.getsize(output_path)
        size_mb = size_bytes / (1024 * 1024)
        print(f"📦 Size: {size_mb:.2f} MB")

        return True
    else:
        print("❌ No images to process")
        return False

if __name__ == '__main__':
    print("Creating Hubi Wireframes PDF...\n")
    create_wireframes_pdf()
