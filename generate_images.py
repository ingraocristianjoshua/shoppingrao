#!/usr/bin/env python3
"""
Generatore di immagini studio premium a bassa risoluzione per shoppingrao.it.
Crea immagini JPEG 480x360 con illuminazione morbida da studio fotografico,
pedana e sagome minimaliste ad alto contrasto.
"""

import os
import math
import subprocess

WIDTH = 480
HEIGHT = 360

def create_studio_canvas(base_tone=(246, 246, 248), vignette=True):
    """Crea una tela con gradiente radiale studio (luce zenitale morbida)."""
    pixels = bytearray(WIDTH * HEIGHT * 3)
    cx, cy = WIDTH / 2, HEIGHT * 0.42
    max_d = math.hypot(WIDTH / 2, HEIGHT / 2)

    for y in range(HEIGHT):
        v_ratio = y / HEIGHT
        for x in range(WIDTH):
            d = math.hypot(x - cx, y - cy) / max_d
            light = 1.0 - (d * 0.18) if vignette else 1.0
            
            r = int(base_tone[0] * light - v_ratio * 4)
            g = int(base_tone[1] * light - v_ratio * 4)
            b = int(base_tone[2] * light - v_ratio * 3)

            idx = (y * WIDTH + x) * 3
            pixels[idx] = max(0, min(255, r))
            pixels[idx+1] = max(0, min(255, g))
            pixels[idx+2] = max(0, min(255, b))
    return pixels

def blend_pixel(pixels, x, y, color, alpha=1.0):
    if 0 <= x < WIDTH and 0 <= y < HEIGHT:
        idx = (int(y) * WIDTH + int(x)) * 3
        inv = 1.0 - alpha
        pixels[idx] = int(pixels[idx] * inv + color[0] * alpha)
        pixels[idx+1] = int(pixels[idx+1] * inv + color[1] * alpha)
        pixels[idx+2] = int(pixels[idx+2] * inv + color[2] * alpha)

def draw_ellipse(pixels, cx, cy, rx, ry, color, alpha=1.0):
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx = (x - cx) / rx
            dy = (y - cy) / ry
            val = dx * dx + dy * dy
            if val <= 1.0:
                edge = 1.0 - math.sqrt(val)
                local_a = min(1.0, edge * 3) * alpha
                blend_pixel(pixels, x, y, color, local_a)

def draw_soft_shadow(pixels, cx, cy, rx, ry, opacity=0.22):
    """Disegna un'ombra di contatto morbida sotto l'oggetto."""
    for y in range(int(cy - ry), int(cy + ry + 1)):
        for x in range(int(cx - rx), int(cx + rx + 1)):
            dx = (x - cx) / rx
            dy = (y - cy) / ry
            val = dx * dx + dy * dy
            if val <= 1.0:
                dist = math.sqrt(val)
                a = (1.0 - dist) ** 1.8 * opacity
                blend_pixel(pixels, x, y, (18, 20, 24), a)

def draw_rounded_rect(pixels, x0, y0, x1, y1, r, color, alpha=1.0):
    x0, x1 = min(x0, x1), max(x0, x1)
    y0, y1 = min(y0, y1), max(y0, y1)
    for y in range(int(y0), int(y1)):
        for x in range(int(x0), int(x1)):
            dx = 0
            if x < x0 + r:
                dx = x0 + r - x
            elif x > x1 - r:
                dx = x - (x1 - r)

            dy = 0
            if y < y0 + r:
                dy = y0 + r - y
            elif y > y1 - r:
                dy = y - (y1 - r)

            if dx > 0 and dy > 0:
                dist = math.hypot(dx, dy)
                if dist <= r:
                    edge = r - dist
                    blend_pixel(pixels, x, y, color, min(1.0, edge) * alpha)
            else:
                blend_pixel(pixels, x, y, color, alpha)

def draw_rect(pixels, x0, y0, x1, y1, color, alpha=1.0):
    for y in range(int(y0), int(y1)):
        for x in range(int(x0), int(x1)):
            blend_pixel(pixels, x, y, color, alpha)

def render_artwork(name, pixels):
    cx = WIDTH // 2
    cy = int(HEIGHT * 0.44)

    draw_soft_shadow(pixels, cx, cy + 96, 120, 20, opacity=0.25)
    draw_soft_shadow(pixels, cx, cy + 98, 70, 10, opacity=0.35)

    dark_titanium = (28, 28, 30)
    space_black = (18, 18, 20)
    silver_edge = (210, 212, 216)
    screen_black = (10, 12, 16)
    pure_white = (255, 255, 255)

    if name == 'smartphone':
        draw_rounded_rect(pixels, cx - 55, cy - 100, cx + 55, cy + 90, 24, silver_edge)
        draw_rounded_rect(pixels, cx - 53, cy - 98, cx + 53, cy + 88, 22, space_black)
        draw_rounded_rect(pixels, cx - 49, cy - 94, cx + 49, cy + 84, 18, (15, 23, 42))
        draw_ellipse(pixels, cx, cy + 20, 42, 50, (0, 113, 227), alpha=0.85)
        draw_ellipse(pixels, cx - 15, cy - 20, 30, 40, (139, 92, 246), alpha=0.7)
        draw_rounded_rect(pixels, cx - 14, cy - 88, cx + 14, cy - 78, 5, space_black)

    elif name == 'cuffie':
        for a in range(-80, 81):
            rad = math.radians(a)
            bx = cx + 72 * math.sin(rad)
            by = (cy - 10) - 62 * math.cos(rad)
            draw_ellipse(pixels, bx, by, 7, 7, dark_titanium, alpha=0.9)
            draw_ellipse(pixels, bx, by, 4, 4, silver_edge, alpha=0.4)
        draw_rounded_rect(pixels, cx - 88, cy - 15, cx - 60, cy + 55, 14, space_black)
        draw_rounded_rect(pixels, cx + 60, cy - 15, cx + 88, cy + 55, 14, space_black)
        draw_rounded_rect(pixels, cx - 86, cy - 10, cx - 64, cy + 50, 11, (50, 52, 56))
        draw_rounded_rect(pixels, cx + 64, cy - 10, cx + 86, cy + 50, 11, (50, 52, 56))

    elif name == 'smartwatch':
        draw_rounded_rect(pixels, cx - 22, cy - 110, cx + 22, cy + 95, 8, (55, 65, 81))
        draw_rounded_rect(pixels, cx - 45, cy - 50, cx + 45, cy + 50, 20, dark_titanium)
        draw_rounded_rect(pixels, cx - 42, cy - 47, cx + 42, cy + 47, 18, (10, 10, 12))
        draw_rounded_rect(pixels, cx + 45, cy - 25, cx + 49, cy - 5, 2, (180, 185, 190))
        draw_ellipse(pixels, cx, cy, 28, 28, (239, 68, 68), alpha=0.9)
        draw_ellipse(pixels, cx, cy, 22, 22, (10, 10, 12), alpha=1.0)
        draw_ellipse(pixels, cx, cy, 20, 20, (34, 197, 94), alpha=0.9)
        draw_ellipse(pixels, cx, cy, 14, 14, (10, 10, 12), alpha=1.0)

    elif name == 'laptop':
        draw_rounded_rect(pixels, cx - 110, cy - 80, cx + 110, cy + 40, 10, space_black)
        draw_rounded_rect(pixels, cx - 104, cy - 74, cx + 104, cy + 34, 6, (15, 23, 42))
        draw_ellipse(pixels, cx, cy - 20, 60, 35, (0, 113, 227), alpha=0.6)
        draw_rounded_rect(pixels, cx - 130, cy + 40, cx + 130, cy + 62, 5, (180, 185, 192))
        draw_rounded_rect(pixels, cx - 128, cy + 42, cx + 128, cy + 56, 3, (120, 125, 132))
        draw_rounded_rect(pixels, cx - 35, cy + 56, cx + 35, cy + 61, 2, (195, 200, 205))

    elif name == 'tablet':
        draw_rounded_rect(pixels, cx - 85, cy - 95, cx + 85, cy + 85, 16, dark_titanium)
        draw_rounded_rect(pixels, cx - 80, cy - 90, cx + 80, cy + 80, 12, screen_black)
        draw_ellipse(pixels, cx, cy - 10, 55, 65, (99, 102, 241), alpha=0.8)
        draw_ellipse(pixels, cx + 20, cy + 15, 45, 50, (236, 72, 153), alpha=0.6)

    elif name == 'speaker':
        draw_rounded_rect(pixels, cx - 50, cy - 75, cx + 50, cy + 75, 24, dark_titanium)
        for gy in range(cy - 65, cy + 65, 6):
            draw_rect(pixels, cx - 45, gy, cx + 45, gy + 1, (45, 48, 55), alpha=0.7)
        draw_ellipse(pixels, cx, cy - 75, 48, 12, (20, 20, 22))
        draw_ellipse(pixels, cx, cy - 75, 12, 3, pure_white, alpha=0.6)

    elif name.startswith('libro'):
        covers = {
            'libro_cleancode': ((24, 76, 120), 'CLEAN CODE'),
            'libro_signoreanelli': ((40, 55, 40), 'TOLKIEN'),
            'libro_1984': ((150, 30, 30), 'ORWELL 1984'),
            'libro_designpatterns': ((35, 45, 75), 'PATTERNS'),
            'libro_sapiens': ((180, 115, 30), 'SAPIENS'),
            'libro_piccoloprincipe': ((45, 65, 140), 'LE PETIT PRINCE')
        }
        b_color, title_text = covers.get(name, ((50, 50, 60), 'BOOK'))

        draw_rect(pixels, cx - 56, cy - 96, cx + 64, cy + 88, (230, 232, 236))
        draw_rounded_rect(pixels, cx - 62, cy - 100, cx + 60, cy + 84, 8, b_color)
        draw_rect(pixels, cx - 62, cy - 100, cx - 46, cy + 84, tuple(max(0, c - 25) for c in b_color))
        draw_rect(pixels, cx - 10, cy - 100, cx + 2, cy - 30, (230, 180, 70))
        draw_rect(pixels, cx - 35, cy - 25, cx + 45, cy - 20, pure_white, alpha=0.9)
        draw_rect(pixels, cx - 35, cy - 14, cx + 30, cy - 10, (200, 210, 220), alpha=0.8)
        draw_ellipse(pixels, cx + 5, cy + 25, 20, 20, pure_white, alpha=0.25)

    elif name == 'giacca':
        draw_rounded_rect(pixels, cx - 75, cy - 65, cx + 75, cy + 70, 18, (30, 41, 59))
        draw_rounded_rect(pixels, cx - 35, cy - 85, cx + 35, cy - 50, 16, (15, 23, 42))
        draw_rect(pixels, cx - 2, cy - 60, cx + 2, cy + 70, (148, 163, 184))
        draw_rounded_rect(pixels, cx - 95, cy - 55, cx - 65, cy + 45, 12, (24, 32, 47))
        draw_rounded_rect(pixels, cx + 65, cy - 55, cx + 95, cy + 45, 12, (24, 32, 47))

    elif name == 'tshirt':
        draw_rounded_rect(pixels, cx - 65, cy - 65, cx + 65, cy + 70, 12, (240, 242, 245))
        draw_rounded_rect(pixels, cx - 90, cy - 60, cx - 55, cy - 5, 8, (230, 232, 236))
        draw_rounded_rect(pixels, cx + 55, cy - 60, cx + 90, cy - 5, 8, (230, 232, 236))
        draw_ellipse(pixels, cx, cy - 65, 26, 14, (246, 246, 248))
        draw_ellipse(pixels, cx, cy - 65, 22, 10, (220, 224, 230))

    elif name == 'jeans':
        draw_rounded_rect(pixels, cx - 50, cy - 90, cx + 50, cy - 25, 6, (30, 58, 100))
        draw_rounded_rect(pixels, cx - 48, cy - 30, cx - 5, cy + 80, 4, (24, 48, 85))
        draw_rounded_rect(pixels, cx + 5, cy - 30, cx + 48, cy + 80, 4, (24, 48, 85))
        draw_ellipse(pixels, cx - 42, cy - 82, 2, 2, (180, 140, 50))
        draw_ellipse(pixels, cx + 42, cy - 82, 2, 2, (180, 140, 50))

    elif name == 'felpa':
        draw_rounded_rect(pixels, cx - 72, cy - 60, cx + 72, cy + 70, 16, (45, 45, 52))
        draw_ellipse(pixels, cx, cy - 72, 32, 26, (35, 35, 40))
        draw_rounded_rect(pixels, cx - 95, cy - 50, cx - 62, cy + 45, 10, (38, 38, 44))
        draw_rounded_rect(pixels, cx + 62, cy - 50, cx + 95, cy + 45, 10, (38, 38, 44))
        draw_rounded_rect(pixels, cx - 40, cy + 15, cx + 40, cy + 55, 8, (35, 35, 40))

    elif name == 'sneakers':
        draw_rounded_rect(pixels, cx - 95, cy + 30, cx + 95, cy + 55, 10, pure_white)
        draw_rect(pixels, cx - 95, cy + 50, cx + 95, cy + 56, (220, 225, 230))
        draw_rounded_rect(pixels, cx - 85, cy - 5, cx + 85, cy + 34, 14, dark_titanium)
        draw_rounded_rect(pixels, cx - 20, cy - 38, cx + 55, cy + 10, 12, (40, 40, 46))
        for ly in range(cy - 28, cy + 2, 8):
            draw_rect(pixels, cx - 8, ly, cx + 18, ly + 2, pure_white, alpha=0.9)

    elif name == 'camicia':
        draw_rounded_rect(pixels, cx - 65, cy - 65, cx + 65, cy + 70, 10, (248, 250, 252))
        draw_rounded_rect(pixels, cx - 90, cy - 55, cx - 55, cy + 40, 8, (240, 243, 246))
        draw_rounded_rect(pixels, cx + 55, cy - 55, cx + 90, cy + 40, 8, (240, 243, 246))
        draw_rounded_rect(pixels, cx - 35, cy - 78, cx + 35, cy - 56, 4, pure_white)
        draw_rect(pixels, cx - 10, cy - 60, cx + 10, cy + 70, (240, 243, 246))
        for by in (cy - 40, cy - 15, cy + 10, cy + 35):
            draw_ellipse(pixels, cx, by, 3, 3, (215, 220, 225))

def generate_image(name, out_jpg_path):
    pixels = create_studio_canvas(base_tone=(246, 247, 249))
    render_artwork(name, pixels)

    temp_ppm = out_jpg_path + '.ppm'
    with open(temp_ppm, 'wb') as f:
        f.write(f"P6\n{WIDTH} {HEIGHT}\n255\n".encode('ascii'))
        f.write(pixels)

    subprocess.run([
        'sips', '-s', 'format', 'jpeg',
        '-s', 'formatOptions', '82',
        temp_ppm, '--out', out_jpg_path
    ], check=True, stdout=subprocess.DEVNULL)
    os.remove(temp_ppm)

def main():
    items = [
        ('smartphone', 'static/immagini/smartphone.jpg'),
        ('cuffie', 'static/immagini/cuffie.jpg'),
        ('smartwatch', 'static/immagini/smartwatch.jpg'),
        ('laptop', 'static/immagini/laptop.jpg'),
        ('tablet', 'static/immagini/tablet.jpg'),
        ('speaker', 'static/immagini/speaker.jpg'),

        ('libro_cleancode', 'static/immagini/libro_cleancode.jpg'),
        ('libro_signoreanelli', 'static/immagini/libro_signoreanelli.jpg'),
        ('libro_1984', 'static/immagini/libro_1984.jpg'),
        ('libro_designpatterns', 'static/immagini/libro_designpatterns.jpg'),
        ('libro_sapiens', 'static/immagini/libro_sapiens.jpg'),
        ('libro_piccoloprincipe', 'static/immagini/libro_piccoloprincipe.jpg'),

        ('giacca', 'static/immagini/giacca.jpg'),
        ('tshirt', 'static/immagini/tshirt.jpg'),
        ('jeans', 'static/immagini/jeans.jpg'),
        ('felpa', 'static/immagini/felpa.jpg'),
        ('sneakers', 'static/immagini/sneakers.jpg'),
        ('camicia', 'static/immagini/camicia.jpg'),
    ]

    for name, path in items:
        generate_image(name, path)
        print(f"Aggiornata: {path}")

if __name__ == '__main__':
    main()
