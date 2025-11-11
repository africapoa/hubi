#!/usr/bin/env python3
"""
Wireframe generator for Hubi Android App UI improvements
Creates clean, professional wireframes showing proposed layout changes
"""

import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, Rectangle, Circle, FancyArrowPatch
import matplotlib.lines as mlines

# Style configuration
COLORS = {
    'background': '#FFFFFF',
    'surface': '#F5F5F5',
    'primary': '#4A90E2',
    'secondary': '#7CB342',
    'text': '#212121',
    'text_secondary': '#757575',
    'border': '#E0E0E0',
    'error': '#D32F2F',
}

def create_base_phone(ax, title):
    """Create base phone frame"""
    ax.set_xlim(0, 375)
    ax.set_ylim(0, 812)
    ax.set_aspect('equal')
    ax.axis('off')

    # Phone frame
    phone = FancyBboxPatch((0, 0), 375, 812, boxstyle="round,pad=0",
                           edgecolor='#333', facecolor=COLORS['background'],
                           linewidth=3, zorder=0)
    ax.add_patch(phone)

    # Status bar
    status_bar = Rectangle((0, 782), 375, 30, facecolor='#F8F8F8', zorder=1)
    ax.add_patch(status_bar)
    ax.text(20, 797, '9:41', fontsize=10, weight='bold')
    ax.text(330, 797, '⚡ 📶', fontsize=10)

    # Title annotation
    ax.text(187.5, 830, title, fontsize=12, weight='bold', ha='center')

def add_top_bar(ax, title, show_back=False, show_actions=True):
    """Add Material 3 top app bar"""
    # Top bar background
    top_bar = Rectangle((0, 722), 375, 60, facecolor=COLORS['surface'], zorder=1)
    ax.add_patch(top_bar)

    x_offset = 20
    if show_back:
        # Back button
        back_circle = Circle((30, 752), 18, facecolor='none',
                           edgecolor=COLORS['text'], linewidth=1.5, zorder=2)
        ax.add_patch(back_circle)
        ax.text(30, 752, '←', fontsize=18, ha='center', va='center', weight='bold')
        x_offset = 60

    # Title
    ax.text(x_offset, 752, title, fontsize=16, weight='bold', va='center')

    if show_actions:
        # Action icons (notifications, filter)
        ax.text(310, 752, '🔔', fontsize=16, ha='center', va='center')
        ax.text(345, 752, '⚙', fontsize=16, ha='center', va='center')

def add_search_bar(ax, y_pos, with_filter_chips=False):
    """Add Material search bar"""
    # Search bar
    search = FancyBboxPatch((20, y_pos), 335, 48, boxstyle="round,pad=8",
                           edgecolor=COLORS['border'], facecolor='white',
                           linewidth=1.5, zorder=2)
    ax.add_patch(search)
    ax.text(50, y_pos + 24, '🔍 Tafuta huduma au eneo...',
           fontsize=11, va='center', color=COLORS['text_secondary'])

    # "Near me" button separated
    if with_filter_chips:
        near_me = FancyBboxPatch((20, y_pos - 60), 100, 36, boxstyle="round,pad=6",
                               edgecolor=COLORS['primary'], facecolor='white',
                               linewidth=1.5, zorder=2)
        ax.add_patch(near_me)
        ax.text(70, y_pos - 42, '📍 Karibu nami', fontsize=9, ha='center', va='center')

def add_bottom_nav(ax):
    """Add Material 3 bottom navigation bar"""
    # Bottom nav background
    bottom_nav = Rectangle((0, 0), 375, 70, facecolor='white',
                          edgecolor=COLORS['border'], linewidth=1, zorder=10)
    ax.add_patch(bottom_nav)

    # Nav items
    nav_items = [
        (60, 'Gundua', '🏠', True),
        (155, 'Ramani', '🗺️', False),
        (250, 'Maudhui', '📋', False),
        (340, 'Mimi', '👤', False),
    ]

    for x, label, icon, active in nav_items:
        color = COLORS['primary'] if active else COLORS['text_secondary']
        ax.text(x, 45, icon, fontsize=18, ha='center', va='center')
        ax.text(x, 20, label, fontsize=9, ha='center', va='center',
               color=color, weight='bold' if active else 'normal')
        if active:
            indicator = Rectangle((x-25, 62), 50, 3, facecolor=COLORS['primary'], zorder=11)
            ax.add_patch(indicator)

def wireframe_1_discover_improved():
    """Improved Discover Screen with better search and filters"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '1. Improved Discover Screen')
    add_top_bar(ax, 'Gundua huduma', show_back=False, show_actions=True)
    add_search_bar(ax, 650, with_filter_chips=True)

    # Category chips
    y = 560
    chips = ['Vyote', 'Usafi', 'Umeme', 'Mifereji', 'Ujenzi']
    x_start = 20
    for i, chip in enumerate(chips):
        width = 70
        chip_box = FancyBboxPatch((x_start + i*75, y), width, 32,
                                 boxstyle="round,pad=6",
                                 edgecolor=COLORS['primary'] if i == 0 else COLORS['border'],
                                 facecolor=COLORS['primary'] if i == 0 else 'white',
                                 linewidth=1.5, zorder=2)
        ax.add_patch(chip_box)
        color = 'white' if i == 0 else COLORS['text']
        ax.text(x_start + i*75 + width/2, y + 16, chip,
               fontsize=9, ha='center', va='center', color=color, weight='bold')

    # Section header
    ax.text(20, 510, 'Maeneo ya hivi karibuni', fontsize=14, weight='bold')
    ax.text(300, 510, 'Tazama yote ›', fontsize=11, color=COLORS['primary'])

    # Horizontal scrolling area cards (Recent areas)
    for i in range(2):
        x = 20 + i*160
        card = FancyBboxPatch((x, 400), 140, 100, boxstyle="round,pad=6",
                             edgecolor=COLORS['border'], facecolor=COLORS['surface'],
                             linewidth=1, zorder=2)
        ax.add_patch(card)
        # Image placeholder
        img_box = Rectangle((x+5, 450), 130, 60, facecolor='#DDD', zorder=3)
        ax.add_patch(img_box)
        ax.text(x+70, 480, '📷', fontsize=20, ha='center', va='center')
        ax.text(x+70, 425, 'Kinondoni', fontsize=10, weight='bold', ha='center')
        ax.text(x+70, 410, '120 watoa huduma', fontsize=8, ha='center', color=COLORS['text_secondary'])

    # Providers section
    ax.text(20, 370, 'Watoa huduma bora', fontsize=14, weight='bold')

    # Provider cards (improved layout)
    for i in range(3):
        y = 320 - i*90
        card = FancyBboxPatch((20, y), 335, 80, boxstyle="round,pad=8",
                             edgecolor=COLORS['border'], facecolor='white',
                             linewidth=1.5, zorder=2)
        ax.add_patch(card)

        # Avatar
        avatar = Circle((50, y+40), 25, facecolor=COLORS['primary'], alpha=0.3, zorder=3)
        ax.add_patch(avatar)
        ax.text(50, y+40, '👤', fontsize=18, ha='center', va='center')

        # Provider info
        ax.text(85, y+60, f'John Cleaning Services', fontsize=11, weight='bold')
        ax.text(85, y+45, 'Usafi · Tangu 2020', fontsize=9, color=COLORS['text_secondary'])

        # Status chips
        open_chip = FancyBboxPatch((85, y+20), 65, 20, boxstyle="round,pad=4",
                                  facecolor=COLORS['secondary'], alpha=0.2,
                                  edgecolor=COLORS['secondary'], linewidth=1, zorder=3)
        ax.add_patch(open_chip)
        ax.text(117, y+30, 'Wazi sasa', fontsize=8, ha='center', va='center', color=COLORS['secondary'], weight='bold')

        # Rating
        ax.text(160, y+30, '⭐ 4.8', fontsize=9, weight='bold')

        # Distance
        ax.text(210, y+30, '2.3 km', fontsize=9, color=COLORS['text_secondary'])

        # Price
        ax.text(320, y+40, 'TSh 50k+', fontsize=10, weight='bold', ha='right')

        # Arrow
        ax.text(340, y+40, '›', fontsize=20, ha='center', va='center', color=COLORS['primary'])

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/01_discover_improved.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_2_map_improved():
    """Improved Map Screen with FAB controls"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '2. Improved Map Screen')
    add_top_bar(ax, 'Ramani · Kinondoni', show_back=True, show_actions=False)

    # Map area
    map_area = Rectangle((0, 70), 375, 652, facecolor='#E8F4F8', zorder=1)
    ax.add_patch(map_area)
    ax.text(187.5, 400, '🗺️ MAP VIEW', fontsize=16, ha='center', va='center',
           color=COLORS['text_secondary'], weight='bold', alpha=0.5)

    # Legend (collapsible)
    legend_box = FancyBboxPatch((20, 630), 110, 70, boxstyle="round,pad=8",
                               facecolor='white', alpha=0.9, zorder=5,
                               edgecolor=COLORS['border'], linewidth=1)
    ax.add_patch(legend_box)
    ax.text(30, 680, 'Maelezo', fontsize=10, weight='bold')
    ax.text(30, 660, '━', fontsize=14, color=COLORS['primary'], weight='bold')
    ax.text(50, 660, 'Njia', fontsize=9)
    ax.text(30, 640, '●', fontsize=14, color=COLORS['primary'], weight='bold')
    ax.text(50, 640, 'Mtoa huduma', fontsize=9)

    # FAB controls on right side
    fab_items = [
        (330, 650, '📍', 'Locate Me'),
        (330, 590, '⚙', 'Filters'),
        (330, 530, '🔍', 'Search'),
    ]

    for x, y, icon, label in fab_items:
        fab = Circle((x, y), 22, facecolor=COLORS['primary'], zorder=6,
                    edgecolor='white', linewidth=2)
        ax.add_patch(fab)
        ax.text(x, y, icon, fontsize=14, ha='center', va='center', color='white')

    # Bottom sheet (improved with drag handle)
    sheet = FancyBboxPatch((0, 70), 375, 200, boxstyle="round,pad=12",
                          facecolor='white', alpha=0.95, zorder=7,
                          edgecolor=COLORS['border'], linewidth=1)
    ax.add_patch(sheet)

    # Drag handle
    handle = Rectangle((165, 260), 45, 4, facecolor=COLORS['border'],
                      zorder=8, transform=ax.transData)
    ax.add_patch(handle)

    # Sheet header
    ax.text(20, 240, 'Watoa huduma (12)', fontsize=13, weight='bold')
    ax.text(340, 240, '⌃', fontsize=16, ha='center', color=COLORS['primary'])

    # Selected provider card in sheet
    selected_card = FancyBboxPatch((20, 150), 335, 70, boxstyle="round,pad=8",
                                  facecolor=COLORS['surface'], zorder=8,
                                  edgecolor=COLORS['primary'], linewidth=2)
    ax.add_patch(selected_card)

    avatar = Circle((50, 185), 22, facecolor=COLORS['primary'], alpha=0.3, zorder=9)
    ax.add_patch(avatar)
    ax.text(50, 185, '👤', fontsize=14, ha='center', va='center')

    ax.text(80, 205, 'Mary Plumbing', fontsize=11, weight='bold')
    ax.text(80, 190, '12 dakika · 2.5 km', fontsize=9, color=COLORS['text_secondary'])
    ax.text(80, 175, 'Mifereji', fontsize=9, color=COLORS['text_secondary'])
    ax.text(290, 185, 'TSh 80k', fontsize=10, weight='bold', ha='right')

    # Action buttons
    book_btn = FancyBboxPatch((20, 90), 100, 40, boxstyle="round,pad=6",
                             facecolor=COLORS['primary'], zorder=8)
    ax.add_patch(book_btn)
    ax.text(70, 110, 'Weka nafasi', fontsize=10, ha='center', va='center',
           color='white', weight='bold')

    nav_btn = FancyBboxPatch((130, 90), 100, 40, boxstyle="round,pad=6",
                            facecolor='white', edgecolor=COLORS['primary'],
                            linewidth=1.5, zorder=8)
    ax.add_patch(nav_btn)
    ax.text(180, 110, '🧭 Elekea', fontsize=10, ha='center', va='center',
           color=COLORS['primary'])

    call_btn = FancyBboxPatch((240, 90), 115, 40, boxstyle="round,pad=6",
                             facecolor='white', edgecolor=COLORS['border'],
                             linewidth=1.5, zorder=8)
    ax.add_patch(call_btn)
    ax.text(297, 110, '📞 Piga simu', fontsize=10, ha='center', va='center')

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/02_map_improved.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_3_booking_improved():
    """Improved Booking Screen with date pickers and sections"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '3. Improved Booking Screen')
    add_top_bar(ax, 'Omba huduma', show_back=True, show_actions=False)

    # Provider summary card
    provider_card = FancyBboxPatch((20, 640), 335, 70, boxstyle="round,pad=10",
                                  facecolor=COLORS['surface'], zorder=2,
                                  edgecolor=COLORS['border'], linewidth=1)
    ax.add_patch(provider_card)

    avatar = Circle((50, 675), 22, facecolor=COLORS['primary'], alpha=0.3, zorder=3)
    ax.add_patch(avatar)
    ax.text(50, 675, '👤', fontsize=14, ha='center', va='center')

    ax.text(80, 690, 'John Cleaning Services', fontsize=12, weight='bold')
    ax.text(80, 673, 'Usafi · Kinondoni', fontsize=9, color=COLORS['text_secondary'])
    ax.text(80, 656, 'Bei ya kawaida: TSh 50,000', fontsize=9, color=COLORS['text_secondary'])

    # Form sections with clear grouping
    y_pos = 600

    # Section 1: Job Details
    ax.text(20, y_pos, 'Maelezo ya huduma', fontsize=12, weight='bold', color=COLORS['primary'])
    y_pos -= 25

    # Description field
    desc_field = FancyBboxPatch((20, y_pos - 65), 335, 70, boxstyle="round,pad=8",
                               edgecolor=COLORS['border'], facecolor='white',
                               linewidth=1.5, zorder=2)
    ax.add_patch(desc_field)
    ax.text(30, y_pos - 10, 'Eleza ombi lako', fontsize=9, color=COLORS['text_secondary'])
    ax.text(30, y_pos - 28, 'Safisha nyumba ya vyumba 2...', fontsize=10)

    y_pos -= 90

    # Section 2: Schedule
    ax.text(20, y_pos, 'Tarehe na muda', fontsize=12, weight='bold', color=COLORS['primary'])
    y_pos -= 25

    # Date picker field (with calendar icon)
    date_field = FancyBboxPatch((20, y_pos - 35), 160, 42, boxstyle="round,pad=8",
                               edgecolor=COLORS['border'], facecolor='white',
                               linewidth=1.5, zorder=2)
    ax.add_patch(date_field)
    ax.text(30, y_pos - 25, 'Tarehe', fontsize=9, color=COLORS['text_secondary'])
    ax.text(30, y_pos - 13, '2025-11-15  📅', fontsize=10)

    # Time picker field (with clock icon)
    time_field = FancyBboxPatch((195, y_pos - 35), 160, 42, boxstyle="round,pad=8",
                               edgecolor=COLORS['border'], facecolor='white',
                               linewidth=1.5, zorder=2)
    ax.add_patch(time_field)
    ax.text(205, y_pos - 25, 'Muda', fontsize=9, color=COLORS['text_secondary'])
    ax.text(205, y_pos - 13, '10:00  🕐', fontsize=10)

    y_pos -= 60

    # Section 3: Contact Info
    ax.text(20, y_pos, 'Mawasiliano', fontsize=12, weight='bold', color=COLORS['primary'])
    y_pos -= 25

    # Name field
    name_field = FancyBboxPatch((20, y_pos - 35), 160, 42, boxstyle="round,pad=8",
                               edgecolor=COLORS['border'], facecolor='white',
                               linewidth=1.5, zorder=2)
    ax.add_patch(name_field)
    ax.text(30, y_pos - 25, 'Jina lako', fontsize=9, color=COLORS['text_secondary'])
    ax.text(30, y_pos - 13, 'Juma Mohamed', fontsize=10)

    # Phone field
    phone_field = FancyBboxPatch((195, y_pos - 35), 160, 42, boxstyle="round,pad=8",
                                edgecolor=COLORS['border'], facecolor='white',
                                linewidth=1.5, zorder=2)
    ax.add_patch(phone_field)
    ax.text(205, y_pos - 25, 'Namba ya simu', fontsize=9, color=COLORS['text_secondary'])
    ax.text(205, y_pos - 13, '+255 712 345 678', fontsize=10)

    y_pos -= 60

    # Section 4: Budget
    ax.text(20, y_pos, 'Bajeti', fontsize=12, weight='bold', color=COLORS['primary'])
    y_pos -= 25

    budget_field = FancyBboxPatch((20, y_pos - 35), 335, 42, boxstyle="round,pad=8",
                                 edgecolor=COLORS['border'], facecolor='white',
                                 linewidth=1.5, zorder=2)
    ax.add_patch(budget_field)
    ax.text(30, y_pos - 25, 'Matarajio ya bei (hiari)', fontsize=9, color=COLORS['text_secondary'])
    ax.text(30, y_pos - 13, 'TSh 45,000 - 55,000', fontsize=10)

    y_pos -= 60

    # Terms checkbox
    checkbox = Rectangle((20, y_pos - 10), 16, 16, facecolor='white',
                         edgecolor=COLORS['border'], linewidth=1.5, zorder=2)
    ax.add_patch(checkbox)
    ax.text(25, y_pos - 2, '✓', fontsize=12, color=COLORS['primary'], weight='bold')
    ax.text(45, y_pos - 2, 'Ninakubali masharti ya huduma', fontsize=9, va='center')

    # Submit button
    submit_btn = FancyBboxPatch((20, 90), 335, 50, boxstyle="round,pad=10",
                               facecolor=COLORS['primary'], zorder=2)
    ax.add_patch(submit_btn)
    ax.text(187.5, 115, 'Wasilisha ombi', fontsize=13, ha='center', va='center',
           color='white', weight='bold')

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/03_booking_improved.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_4_status_timeline():
    """Improved Job Status Screen with timeline and actions"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '4. Improved Job Status Screen')
    add_top_bar(ax, 'Hali ya ombi', show_back=True, show_actions=False)

    # Provider summary
    provider_card = FancyBboxPatch((20, 640), 335, 70, boxstyle="round,pad=10",
                                  facecolor=COLORS['surface'], zorder=2,
                                  edgecolor=COLORS['border'], linewidth=1)
    ax.add_patch(provider_card)

    avatar = Circle((50, 675), 22, facecolor=COLORS['primary'], alpha=0.3, zorder=3)
    ax.add_patch(avatar)
    ax.text(50, 675, '👤', fontsize=14, ha='center', va='center')

    ax.text(80, 690, 'John Cleaning Services', fontsize=12, weight='bold')
    ax.text(80, 673, 'Usafi · Kinondoni', fontsize=9, color=COLORS['text_secondary'])
    ax.text(80, 656, 'Ombi #JOB-12345', fontsize=9, color=COLORS['text_secondary'])

    # Status timeline
    y_start = 600
    ax.text(20, y_start, 'Mwenendo wa ombi', fontsize=12, weight='bold', color=COLORS['primary'])

    timeline_items = [
        ('Requested', 'Limetumwa', True, '9:41 AM', COLORS['primary']),
        ('Accepted', 'Limekubaliwa', True, '9:45 AM', COLORS['primary']),
        ('In Progress', 'Inaendelea', True, '10:15 AM', COLORS['secondary']),
        ('Completed', 'Kumalizika', False, '', COLORS['text_secondary']),
    ]

    y = y_start - 40
    for i, (title, swahili, completed, time, color) in enumerate(timeline_items):
        # Timeline dot
        if completed:
            dot = Circle((40, y), 8, facecolor=color, zorder=3, edgecolor='white', linewidth=2)
        else:
            dot = Circle((40, y), 8, facecolor='white', zorder=3, edgecolor=color, linewidth=2)
        ax.add_patch(dot)

        # Connecting line (except for last item)
        if i < len(timeline_items) - 1:
            line_color = color if completed else COLORS['border']
            ax.plot([40, 40], [y-10, y-65], color=line_color, linewidth=2, zorder=2)

        # Status text
        weight = 'bold' if completed else 'normal'
        ax.text(65, y+5, swahili, fontsize=11, weight=weight, color=color)
        ax.text(65, y-10, title, fontsize=9, color=COLORS['text_secondary'])
        if time:
            ax.text(320, y, time, fontsize=9, color=COLORS['text_secondary'], ha='right')

        y -= 75

    # Current status card
    status_card = FancyBboxPatch((20, 240), 335, 90, boxstyle="round,pad=12",
                                facecolor=COLORS['secondary'], alpha=0.1, zorder=2,
                                edgecolor=COLORS['secondary'], linewidth=2)
    ax.add_patch(status_card)

    ax.text(30, 310, '⏳ Huduma inaendelea', fontsize=13, weight='bold', color=COLORS['secondary'])
    ax.text(30, 290, 'Mtoa huduma yuko njiani kwako.', fontsize=10)
    ax.text(30, 270, 'Muda uliosalia: ~25 dakika', fontsize=10)
    ax.text(30, 250, 'Tarehe: 15 Nov 2025, 10:00 AM', fontsize=9, color=COLORS['text_secondary'])

    # Action buttons
    y_btn = 180

    # Call provider
    call_btn = FancyBboxPatch((20, y_btn), 160, 45, boxstyle="round,pad=8",
                             facecolor=COLORS['primary'], zorder=2)
    ax.add_patch(call_btn)
    ax.text(100, y_btn+22, '📞 Piga simu', fontsize=11, ha='center', va='center',
           color='white', weight='bold')

    # View on map
    map_btn = FancyBboxPatch((195, y_btn), 160, 45, boxstyle="round,pad=8",
                            facecolor='white', edgecolor=COLORS['primary'],
                            linewidth=1.5, zorder=2)
    ax.add_patch(map_btn)
    ax.text(275, y_btn+22, '🗺️ Ramani', fontsize=11, ha='center', va='center',
           color=COLORS['primary'])

    # Cancel/Modify buttons
    y_btn = 120

    modify_btn = FancyBboxPatch((20, y_btn), 160, 40, boxstyle="round,pad=6",
                               facecolor='white', edgecolor=COLORS['border'],
                               linewidth=1.5, zorder=2)
    ax.add_patch(modify_btn)
    ax.text(100, y_btn+20, 'Badilisha', fontsize=10, ha='center', va='center')

    cancel_btn = FancyBboxPatch((195, y_btn), 160, 40, boxstyle="round,pad=6",
                               facecolor='white', edgecolor=COLORS['error'],
                               linewidth=1.5, zorder=2)
    ax.add_patch(cancel_btn)
    ax.text(275, y_btn+20, 'Ghairi ombi', fontsize=10, ha='center', va='center',
           color=COLORS['error'])

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/04_job_status_timeline.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_5_filter_modal():
    """Filter/Settings modal overlay"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '5. Filter Modal')
    add_top_bar(ax, 'Ramani', show_back=True, show_actions=False)

    # Dimmed background
    dim = Rectangle((0, 0), 375, 722, facecolor='black', alpha=0.5, zorder=5)
    ax.add_patch(dim)

    # Modal
    modal = FancyBboxPatch((20, 180), 335, 480, boxstyle="round,pad=15",
                          facecolor='white', zorder=6, edgecolor=COLORS['border'], linewidth=2)
    ax.add_patch(modal)

    # Modal header
    ax.text(40, 640, 'Vichujio', fontsize=16, weight='bold')
    close_btn = Circle((330, 640), 15, facecolor=COLORS['surface'], zorder=7)
    ax.add_patch(close_btn)
    ax.text(330, 640, '✕', fontsize=14, ha='center', va='center', weight='bold')

    # Filter sections
    y = 600

    # Section 1: Availability
    ax.text(40, y, 'Upatikanaji', fontsize=12, weight='bold', color=COLORS['primary'])
    y -= 30

    # Switch toggle
    toggle_bg = FancyBboxPatch((40, y-10), 295, 35, boxstyle="round,pad=6",
                              facecolor=COLORS['surface'], zorder=7)
    ax.add_patch(toggle_bg)
    ax.text(50, y+5, 'Wazi sasa tu', fontsize=11)
    toggle = FancyBboxPatch((305, y-5), 25, 25, boxstyle="round,pad=6",
                           facecolor=COLORS['primary'], zorder=8)
    ax.add_patch(toggle)
    ax.text(317, y+8, '✓', fontsize=10, color='white', ha='center', va='center', weight='bold')

    y -= 50

    # Section 2: Categories
    ax.text(40, y, 'Aina ya huduma', fontsize=12, weight='bold', color=COLORS['primary'])
    y -= 30

    categories = [
        ('Usafi', True),
        ('Umeme', False),
        ('Mifereji', True),
        ('Ujenzi', False),
        ('Uzuzi', False),
        ('Elimu', False),
    ]

    for i, (cat, selected) in enumerate(categories):
        row = i // 2
        col = i % 2
        x = 40 + col * 155
        y_pos = y - row * 40

        cat_chip = FancyBboxPatch((x, y_pos-10), 140, 35, boxstyle="round,pad=6",
                                 facecolor=COLORS['primary'] if selected else 'white',
                                 edgecolor=COLORS['primary'], linewidth=1.5, zorder=7)
        ax.add_patch(cat_chip)
        color = 'white' if selected else COLORS['text']
        ax.text(x+70, y_pos+7, cat, fontsize=10, ha='center', va='center',
               color=color, weight='bold' if selected else 'normal')

    y -= 140

    # Section 3: Distance
    ax.text(40, y, 'Umbali kutoka kwako', fontsize=12, weight='bold', color=COLORS['primary'])
    y -= 30

    # Slider
    slider_bg = Rectangle((40, y-5), 295, 4, facecolor=COLORS['border'], zorder=7)
    ax.add_patch(slider_bg)
    slider_active = Rectangle((40, y-5), 180, 4, facecolor=COLORS['primary'], zorder=8)
    ax.add_patch(slider_active)
    slider_thumb = Circle((220, y-3), 10, facecolor=COLORS['primary'], zorder=9,
                         edgecolor='white', linewidth=2)
    ax.add_patch(slider_thumb)
    ax.text(40, y-25, '0 km', fontsize=9, color=COLORS['text_secondary'])
    ax.text(335, y-25, '20 km', fontsize=9, color=COLORS['text_secondary'], ha='right')
    ax.text(220, y-25, '10 km', fontsize=10, ha='center', weight='bold', color=COLORS['primary'])

    y -= 50

    # Apply button
    apply_btn = FancyBboxPatch((40, 210), 295, 48, boxstyle="round,pad=10",
                              facecolor=COLORS['primary'], zorder=7)
    ax.add_patch(apply_btn)
    ax.text(187.5, 234, 'Tumia vichujio', fontsize=12, ha='center', va='center',
           color='white', weight='bold')

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/05_filter_modal.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_6_profile_screen():
    """Profile/Account screen"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '6. Profile Screen')
    add_top_bar(ax, 'Wasifu wangu', show_back=False, show_actions=True)

    # Profile header
    profile_header = Rectangle((0, 600), 375, 122, facecolor=COLORS['primary'],
                               alpha=0.1, zorder=1)
    ax.add_patch(profile_header)

    # Profile avatar
    avatar_bg = Circle((187.5, 650), 45, facecolor=COLORS['primary'], zorder=2)
    ax.add_patch(avatar_bg)
    ax.text(187.5, 650, '👤', fontsize=35, ha='center', va='center')

    ax.text(187.5, 615, 'Juma Mohamed', fontsize=14, ha='center', weight='bold')
    ax.text(187.5, 600, '+255 712 345 678', fontsize=10, ha='center', color=COLORS['text_secondary'])

    # Menu sections
    y = 560

    # Section: Account
    ax.text(20, y, 'Akaunti', fontsize=11, color=COLORS['text_secondary'], weight='bold')
    y -= 25

    menu_items_account = [
        ('📝', 'Hariri wasifu', '›'),
        ('🔔', 'Arifa', '›'),
        ('💳', 'Malipo', '›'),
    ]

    for icon, label, arrow in menu_items_account:
        item_bg = FancyBboxPatch((20, y-35), 335, 45, boxstyle="round,pad=8",
                                facecolor='white', edgecolor=COLORS['border'],
                                linewidth=1, zorder=2)
        ax.add_patch(item_bg)
        ax.text(35, y-12, icon, fontsize=16, va='center')
        ax.text(65, y-12, label, fontsize=11, va='center')
        ax.text(340, y-12, arrow, fontsize=18, ha='center', va='center',
               color=COLORS['primary'])
        y -= 55

    y -= 20

    # Section: History
    ax.text(20, y, 'Historia', fontsize=11, color=COLORS['text_secondary'], weight='bold')
    y -= 25

    menu_items_history = [
        ('📋', 'Maudhui yangu', '12'),
        ('⭐', 'Vipenzi', '5'),
        ('💬', 'Tathmini', '›'),
    ]

    for icon, label, badge in menu_items_history:
        item_bg = FancyBboxPatch((20, y-35), 335, 45, boxstyle="round,pad=8",
                                facecolor='white', edgecolor=COLORS['border'],
                                linewidth=1, zorder=2)
        ax.add_patch(item_bg)
        ax.text(35, y-12, icon, fontsize=16, va='center')
        ax.text(65, y-12, label, fontsize=11, va='center')

        if badge.isdigit():
            badge_bg = Circle((330, y-12), 12, facecolor=COLORS['primary'], zorder=3)
            ax.add_patch(badge_bg)
            ax.text(330, y-12, badge, fontsize=9, ha='center', va='center',
                   color='white', weight='bold')
        else:
            ax.text(340, y-12, badge, fontsize=18, ha='center', va='center',
                   color=COLORS['primary'])
        y -= 55

    y -= 20

    # Section: Support
    ax.text(20, y, 'Msaada', fontsize=11, color=COLORS['text_secondary'], weight='bold')
    y -= 25

    menu_items_support = [
        ('❓', 'Msaada', '›'),
        ('ℹ️', 'Kuhusu', '›'),
        ('🚪', 'Toka', '›'),
    ]

    for icon, label, arrow in menu_items_support:
        item_bg = FancyBboxPatch((20, y-35), 335, 45, boxstyle="round,pad=8",
                                facecolor='white', edgecolor=COLORS['border'],
                                linewidth=1, zorder=2)
        ax.add_patch(item_bg)
        ax.text(35, y-12, icon, fontsize=16, va='center')
        ax.text(65, y-12, label, fontsize=11, va='center')
        ax.text(340, y-12, arrow, fontsize=18, ha='center', va='center',
               color=COLORS['primary'])
        y -= 55

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/06_profile_screen.png', dpi=150, bbox_inches='tight')
    plt.close()

def wireframe_7_my_bookings():
    """My Bookings/Orders screen"""
    fig, ax = plt.subplots(figsize=(8, 14))
    create_base_phone(ax, '7. My Bookings Screen')
    add_top_bar(ax, 'Maudhui yangu', show_back=False, show_actions=False)

    # Tabs
    tab_bg = Rectangle((0, 682), 375, 40, facecolor=COLORS['surface'], zorder=1)
    ax.add_patch(tab_bg)

    tabs = [
        (70, 'Yanaendelea', True),
        (190, 'Yaliyokamilika', False),
        (310, 'Yalifutwa', False),
    ]

    for x, label, active in tabs:
        color = COLORS['primary'] if active else COLORS['text_secondary']
        weight = 'bold' if active else 'normal'
        ax.text(x, 702, label, fontsize=10, ha='center', va='center',
               color=color, weight=weight)
        if active:
            indicator = Rectangle((x-35, 684), 70, 3, facecolor=COLORS['primary'], zorder=2)
            ax.add_patch(indicator)

    # Booking cards
    bookings = [
        ('John Cleaning', 'Usafi', 'IN_PROGRESS', '15 Nov, 10:00 AM', 'TSh 50,000'),
        ('Mary Plumbing', 'Mifereji', 'ACCEPTED', '16 Nov, 2:00 PM', 'TSh 80,000'),
        ('Ahmed Electric', 'Umeme', 'REQUESTED', '17 Nov, 9:00 AM', 'TSh 120,000'),
    ]

    y_start = 640
    for i, (name, category, status, time, price) in enumerate(bookings):
        y = y_start - i*130

        # Card
        card = FancyBboxPatch((20, y-100), 335, 110, boxstyle="round,pad=12",
                             facecolor='white', edgecolor=COLORS['border'],
                             linewidth=1.5, zorder=2)
        ax.add_patch(card)

        # Status badge
        status_colors = {
            'IN_PROGRESS': (COLORS['secondary'], 'Inaendelea'),
            'ACCEPTED': (COLORS['primary'], 'Imekubaliwa'),
            'REQUESTED': (COLORS['text_secondary'], 'Imeombwa'),
        }
        badge_color, status_text = status_colors[status]

        status_badge = FancyBboxPatch((30, y-20), 90, 22, boxstyle="round,pad=4",
                                     facecolor=badge_color, alpha=0.2,
                                     edgecolor=badge_color, linewidth=1, zorder=3)
        ax.add_patch(status_badge)
        ax.text(75, y-9, status_text, fontsize=8, ha='center', va='center',
               color=badge_color, weight='bold')

        # Provider info
        ax.text(30, y-35, name, fontsize=12, weight='bold')
        ax.text(30, y-50, f'{category} · {time}', fontsize=9, color=COLORS['text_secondary'])
        ax.text(30, y-65, f'Ombi #JOB-{1000+i}', fontsize=8, color=COLORS['text_secondary'])

        # Price
        ax.text(325, y-35, price, fontsize=11, weight='bold', ha='right')

        # Action buttons
        view_btn = FancyBboxPatch((30, y-92), 100, 28, boxstyle="round,pad=4",
                                 facecolor=COLORS['primary'], zorder=3)
        ax.add_patch(view_btn)
        ax.text(80, y-78, 'Tazama', fontsize=9, ha='center', va='center',
               color='white', weight='bold')

        contact_btn = FancyBboxPatch((140, y-92), 100, 28, boxstyle="round,pad=4",
                                    facecolor='white', edgecolor=COLORS['border'],
                                    linewidth=1, zorder=3)
        ax.add_patch(contact_btn)
        ax.text(190, y-78, '📞 Wasiliana', fontsize=9, ha='center', va='center')

        # Arrow
        ax.text(340, y-55, '›', fontsize=20, ha='center', va='center', color=COLORS['primary'])

    add_bottom_nav(ax)

    plt.tight_layout()
    plt.savefig('wireframes/07_my_bookings.png', dpi=150, bbox_inches='tight')
    plt.close()

def main():
    """Generate all wireframes"""
    print("Generating Hubi Android App Wireframes...")

    wireframe_1_discover_improved()
    print("✓ Generated: 01_discover_improved.png")

    wireframe_2_map_improved()
    print("✓ Generated: 02_map_improved.png")

    wireframe_3_booking_improved()
    print("✓ Generated: 03_booking_improved.png")

    wireframe_4_status_timeline()
    print("✓ Generated: 04_job_status_timeline.png")

    wireframe_5_filter_modal()
    print("✓ Generated: 05_filter_modal.png")

    wireframe_6_profile_screen()
    print("✓ Generated: 06_profile_screen.png")

    wireframe_7_my_bookings()
    print("✓ Generated: 07_my_bookings.png")

    print("\n✅ All wireframes generated successfully!")
    print(f"📁 Location: design/wireframes/")

if __name__ == '__main__':
    main()
