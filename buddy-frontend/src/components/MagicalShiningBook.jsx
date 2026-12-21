import React, { useEffect, useRef, useState } from 'react';

const FLIPPING_PAGES = Array.from({ length: 50 }, (_, index) => ({
  id: index,
  delay: -((49 - index) * 2.5),
  curl: [1.0, 0.93, 1.07, 0.96, 1.04, 0.98, 1.02][index % 7],
  frontPage: index * 2 + 1,
  backPage: index * 2 + 2,
  frontVariant: [2, 4, 6, 1, 3, 5, 0][index % 7],
  backVariant: [3, 5, 0, 4, 6, 2, 1][index % 7],
}));

const PAGE_LAYOUTS = [
  {
    hasTitle: true,
    titleWidth: 54,
    blocks: [
      [92, 86, 95, 71],
      [88, 96, 82, 91, 64],
      [94, 79, 89, 48],
    ],
  },
  {
    hasTitle: false,
    blocks: [
      [96, 89, 83, 94, 77],
      [91, 85, 93, 58],
      [87, 95, 81, 90, 62],
    ],
  },
  {
    hasTitle: true,
    titleWidth: 46,
    blocks: [
      [89, 94, 78, 86],
      [95, 84, 91, 69],
      [92, 88, 74, 53],
    ],
  },
  {
    hasTitle: false,
    blocks: [
      [84, 95, 90, 66],
      [93, 88, 96, 82, 74],
      [90, 76, 87, 92, 45],
    ],
  },
  {
    hasTitle: false,
    blocks: [
      [95, 81, 92, 87, 59],
      [88, 94, 79, 91],
      [96, 85, 90, 73, 51],
    ],
  },
  {
    hasTitle: true,
    titleWidth: 60,
    blocks: [
      [91, 85, 96, 68],
      [87, 93, 80, 94, 57],
      [90, 84, 62],
    ],
  },
  {
    hasTitle: false,
    blocks: [
      [93, 90, 76, 88, 65],
      [86, 95, 89, 72],
      [94, 83, 91, 85, 42],
    ],
  },
];

const ANIMATED_BOOK_STYLES = `
  .ab-stage {
    --ab-book-w: 528px;
    --ab-book-h: 318px;
    --ab-page-w: 220px;
    --ab-page-h: 292px;
    --ab-spine-w: 26px;
    --ab-block-depth: 24px;
    --ab-cover-depth: 7px;
    --ab-flip-duration: 125s;

    position: relative;
    width: 100%;
    height: 100%;
    min-height: 320px;
    display: flex;
    align-items: center;
    justify-content: center;
    overflow: hidden;
    user-select: none;
    background: transparent;
    perspective: 2100px;
    perspective-origin: 50% 34%;
  }

  .ab-scaler {
    position: relative;
    width: var(--ab-book-w);
    height: calc(var(--ab-book-h) + 34px);
    transform: scale(var(--ab-scale, 1));
    transform-style: preserve-3d;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .ab-book {
    position: relative;
    width: var(--ab-book-w);
    height: var(--ab-book-h);
    transform-style: preserve-3d;
    transform: translateY(-10px) rotateX(22deg) rotateZ(0deg);
  }

  /* ==========================================================================
     Grounded Multi-Layer Contact & Ambient Shadows
     ========================================================================== */

  .ab-ambient-shadow {
    position: absolute;
    left: 50%;
    top: 54%;
    width: 102%;
    height: 94%;
    border-radius: 22px;
    transform: translate(-50%, -44%) translateZ(-14px);
    background: radial-gradient(
      ellipse at 50% 52%,
      rgba(0, 0, 0, 0.28) 0%,
      rgba(0, 0, 0, 0.16) 48%,
      rgba(0, 0, 0, 0.05) 74%,
      rgba(0, 0, 0, 0) 100%
    );
    filter: blur(18px);
    pointer-events: none;
  }

  .ab-contact-shadow {
    position: absolute;
    left: 50%;
    top: 51%;
    width: 97%;
    height: 96%;
    border-radius: 12px;
    transform: translate(-50%, -47%) translateZ(-9px);
    background: linear-gradient(
      90deg,
      rgba(0, 0, 0, 0.26) 0%,
      rgba(0, 0, 0, 0.36) 24%,
      rgba(0, 0, 0, 0.52) 50%,
      rgba(0, 0, 0, 0.36) 76%,
      rgba(0, 0, 0, 0.26) 100%
    );
    filter: blur(6px);
    pointer-events: none;
  }

  /* ==========================================================================
     Hardcover Boards — Textured Matte Black Leather/Cloth, Hinges & Emboss
     ========================================================================== */

  .ab-cover {
    position: absolute;
    top: 0;
    width: calc(var(--ab-page-w) + 32px);
    height: var(--ab-book-h);
    transform-style: preserve-3d;
    background-color: #161618;
    background-image:
      repeating-linear-gradient(
        45deg,
        rgba(255, 255, 255, 0.018) 0px,
        rgba(255, 255, 255, 0.018) 1px,
        transparent 1px,
        transparent 3px
      ),
      repeating-linear-gradient(
        -45deg,
        rgba(0, 0, 0, 0.16) 0px,
        rgba(0, 0, 0, 0.16) 1px,
        transparent 1px,
        transparent 3px
      ),
      radial-gradient(
        circle at 28% 24%,
        rgba(255, 255, 255, 0.055) 0%,
        rgba(255, 255, 255, 0.015) 45%,
        rgba(0, 0, 0, 0.22) 100%
      ),
      linear-gradient(155deg, #242427 0%, #171719 52%, #0e0e10 100%);
    box-shadow:
      inset 0 1px 1px rgba(255, 255, 255, 0.14),
      inset 0 -2px 3px rgba(0, 0, 0, 0.85),
      0 10px 22px rgba(0, 0, 0, 0.26);
  }

  .ab-cover--left {
    right: calc(50% + var(--ab-spine-w) / 2 - 4px);
    border-radius: 10px 2px 2px 10px;
    transform: translateZ(0px) rotateY(1.4deg);
    transform-origin: right center;
  }

  .ab-cover--right {
    left: calc(50% + var(--ab-spine-w) / 2 - 4px);
    border-radius: 2px 10px 10px 2px;
    transform: translateZ(0px) rotateY(-1.4deg);
    transform-origin: left center;
  }

  /* Subtle leather turn-in border on inner hardcover surface */
  .ab-cover-frame {
    position: absolute;
    inset: 5px;
    pointer-events: none;
    border: 1px solid rgba(255, 255, 255, 0.045);
    box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.48);
  }

  .ab-cover--left .ab-cover-frame {
    border-radius: 6px 1px 1px 6px;
    border-right: none;
  }

  .ab-cover--right .ab-cover-frame {
    border-radius: 1px 6px 6px 1px;
    border-left: none;
  }

  /* Realistic French-joint cover hinge groove near the spine */
  .ab-cover-hinge {
    position: absolute;
    top: 2px;
    bottom: 2px;
    width: 8px;
    pointer-events: none;
  }

  .ab-cover-hinge--left {
    right: 3px;
    background: linear-gradient(
      90deg,
      rgba(255, 255, 255, 0.06) 0%,
      rgba(0, 0, 0, 0.72) 38%,
      rgba(0, 0, 0, 0.84) 55%,
      rgba(255, 255, 255, 0.09) 78%,
      rgba(0, 0, 0, 0.45) 100%
    );
  }

  .ab-cover-hinge--right {
    left: 3px;
    background: linear-gradient(
      90deg,
      rgba(0, 0, 0, 0.45) 0%,
      rgba(255, 255, 255, 0.09) 22%,
      rgba(0, 0, 0, 0.84) 45%,
      rgba(0, 0, 0, 0.72) 62%,
      rgba(255, 255, 255, 0.06) 100%
    );
  }

  /* Subtle blind-embossed BUDDY logo on the exposed front cover margin */
  .ab-front-emboss {
    position: absolute;
    left: 7px;
    top: 50%;
    transform: translateY(-50%);
    width: 17px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    pointer-events: none;
  }

  .ab-emboss-rule {
    width: 1px;
    height: 36px;
    background: linear-gradient(
      180deg,
      transparent 0%,
      rgba(0, 0, 0, 0.85) 35%,
      rgba(0, 0, 0, 0.85) 65%,
      transparent 100%
    );
    box-shadow: 0.75px 0 0 rgba(255, 255, 255, 0.08);
  }

  .ab-emboss-text {
    writing-mode: vertical-rl;
    transform: rotate(180deg);
    font-family: ui-serif, Georgia, Cambria, 'Times New Roman', Times, serif;
    font-size: 9.5px;
    font-weight: 700;
    letter-spacing: 0.34em;
    text-indent: 0.34em;
    line-height: 1;
    color: rgba(10, 10, 11, 0.86);
    text-shadow:
      0.75px 0.75px 0 rgba(255, 255, 255, 0.11),
      -0.6px -0.6px 1px rgba(0, 0, 0, 0.95);
  }

  /* Physical hardcover board thickness edges */
  .ab-cover-edge {
    position: absolute;
    background: #101012;
  }

  .ab-cover-edge--front {
    left: 2px;
    right: 2px;
    bottom: 0;
    height: var(--ab-cover-depth);
    transform-origin: bottom center;
    transform: rotateX(-90deg);
    background: linear-gradient(
      180deg,
      #27272a 0%,
      #141416 42%,
      #09090b 100%
    );
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.12);
  }

  .ab-cover-edge--top {
    left: 2px;
    right: 2px;
    top: 0;
    height: var(--ab-cover-depth);
    transform-origin: top center;
    transform: rotateX(90deg);
    background: linear-gradient(180deg, #1b1b1e 0%, #0d0d0f 100%);
  }

  .ab-cover-edge--side-left {
    top: 4px;
    bottom: 4px;
    left: 0;
    width: var(--ab-cover-depth);
    transform-origin: left center;
    transform: rotateY(90deg);
    background: linear-gradient(90deg, #2a2a2e 0%, #151517 50%, #09090b 100%);
  }

  .ab-cover-edge--side-right {
    top: 4px;
    bottom: 4px;
    right: 0;
    width: var(--ab-cover-depth);
    transform-origin: right center;
    transform: rotateY(-90deg);
    background: linear-gradient(270deg, #2a2a2e 0%, #151517 50%, #09090b 100%);
  }

  /* ==========================================================================
     Curved Physical Spine & Woven Endbands
     ========================================================================== */

  .ab-spine {
    position: absolute;
    left: 50%;
    top: 0;
    width: var(--ab-spine-w);
    height: var(--ab-book-h);
    transform: translateX(-50%) translateZ(-4px);
    transform-style: preserve-3d;
    border-radius: 5px;
    background-color: #141416;
    background-image:
      repeating-linear-gradient(
        45deg,
        rgba(255, 255, 255, 0.015) 0px,
        rgba(255, 255, 255, 0.015) 1px,
        transparent 1px,
        transparent 3px
      ),
      linear-gradient(
        90deg,
        #080809 0%,
        #1e1e21 16%,
        #2b2b2f 34%,
        #1a1a1d 50%,
        #2b2b2f 66%,
        #1e1e21 84%,
        #080809 100%
      );
    box-shadow:
      inset 0 4px 7px rgba(0, 0, 0, 0.72),
      inset 0 -6px 10px rgba(0, 0, 0, 0.88),
      0 8px 16px rgba(0, 0, 0, 0.36);
    display: flex;
    flex-direction: column;
    justify-content: space-evenly;
    align-items: center;
    padding: 32px 0;
    box-sizing: border-box;
  }

  /* Curved bottom lip of the spine */
  .ab-spine-cap {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: calc(var(--ab-cover-depth) + 3px);
    transform-origin: bottom center;
    transform: rotateX(-90deg);
    border-radius: 0 0 10px 10px;
    background: radial-gradient(
      ellipse at 50% 0%,
      #2c2c30 0%,
      #141416 60%,
      #070708 100%
    );
  }

  /* Woven cloth headband and tailband at top/bottom of page spine */
  .ab-endband {
    position: absolute;
    left: 3px;
    right: 3px;
    height: 5px;
    border-radius: 2px;
    transform: translateZ(6px);
    background: repeating-linear-gradient(
      90deg,
      #1a1a1c 0px,
      #1a1a1c 2px,
      #d8ccb4 2px,
      #d8ccb4 4px
    );
    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.55);
  }

  .ab-endband--top {
    top: 10px;
  }

  .ab-endband--bottom {
    bottom: 10px;
  }

  .ab-spine-rib {
    width: 78%;
    height: 2px;
    border-radius: 1px;
    background: linear-gradient(90deg, #0d0d0e, #3f3f45, #0d0d0e);
    opacity: 0.7;
  }

  /* ==========================================================================
     Stationary Blue Fabric Bookmark Ribbon
     ========================================================================== */

  .ab-bookmark-wrap {
    position: absolute;
    left: 50%;
    top: calc(var(--ab-book-h) - 18px);
    width: 14px;
    height: 58px;
    transform: translateX(-50%) translateZ(1px) rotate(-3.5deg);
    transform-origin: top center;
    transform-style: preserve-3d;
    pointer-events: none;
  }

  .ab-bookmark-shadow {
    position: absolute;
    left: 2px;
    top: 10px;
    width: 13px;
    height: 49px;
    clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 84%, 0 100%);
    background: rgba(0, 0, 0, 0.3);
    filter: blur(3px);
    transform: translateZ(-5px);
  }

  .ab-bookmark {
    position: absolute;
    inset: 0;
    clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 84%, 0 100%);
    background-color: #214068;
    background-image:
      repeating-linear-gradient(
        0deg,
        rgba(255, 255, 255, 0.055) 0px,
        rgba(255, 255, 255, 0.055) 1px,
        rgba(0, 0, 0, 0.12) 1px,
        rgba(0, 0, 0, 0.12) 2.5px
      ),
      linear-gradient(
        90deg,
        #152a45 0%,
        #2b5182 28%,
        #315b92 52%,
        #22416b 82%,
        #13263e 100%
      ),
      linear-gradient(
        180deg,
        rgba(0, 0, 0, 0.46) 0%,
        rgba(0, 0, 0, 0.06) 24%,
        rgba(255, 255, 255, 0.08) 54%,
        rgba(0, 0, 0, 0.18) 100%
      );
    box-shadow:
      inset 1px 0 0 rgba(255, 255, 255, 0.14),
      inset -1px 0 0 rgba(0, 0, 0, 0.35);
  }

  /* ==========================================================================
     Warm Ivory Static Page Blocks, Layered Edges & Deep Inner Gutter
     ========================================================================== */

  .ab-block {
    position: absolute;
    top: 13px;
    width: var(--ab-page-w);
    height: var(--ab-page-h);
    transform-style: preserve-3d;
  }

  .ab-block--left {
    right: calc(50% + 0.5px);
    transform: translateZ(var(--ab-block-depth));
  }

  .ab-block--right {
    left: calc(50% + 0.5px);
    transform: translateZ(var(--ab-block-depth));
  }

  .ab-block-surface {
    position: absolute;
    inset: 0;
    border: 1px solid #d5c8b0;
    overflow: hidden;
  }

  /* Subtle warm paper fiber grain layered onto every page face */
  .ab-block-surface::before,
  .ab-seg-face::before {
    content: '';
    position: absolute;
    inset: 0;
    pointer-events: none;
    background-image:
      repeating-linear-gradient(
        0deg,
        rgba(125, 106, 78, 0.022) 0px,
        rgba(125, 106, 78, 0.022) 1px,
        transparent 1px,
        transparent 3px
      ),
      repeating-linear-gradient(
        90deg,
        rgba(96, 80, 56, 0.018) 0px,
        rgba(96, 80, 56, 0.018) 1px,
        transparent 1px,
        transparent 4px
      );
    z-index: 2;
  }

  .ab-block-surface--left {
    border-right: none;
    border-radius: 3px 0 0 3px;
    background: linear-gradient(
      90deg,
      #e6dcc7 0%,
      #f3ecdc 9%,
      #faf5e8 36%,
      #f6efe0 68%,
      #e4d7be 88%,
      #c4b59a 96%,
      #a8987e 100%
    );
    box-shadow:
      inset -20px 0 26px -14px rgba(40, 32, 20, 0.42),
      inset 3px 0 6px -3px rgba(60, 48, 30, 0.16);
  }

  .ab-block-surface--right {
    border-left: none;
    border-radius: 0 3px 3px 0;
    background: linear-gradient(
      90deg,
      #a8987e 0%,
      #c4b59a 4%,
      #e4d7be 12%,
      #f6efe0 32%,
      #faf5e8 64%,
      #f3ecdc 91%,
      #e6dcc7 100%
    );
    box-shadow:
      inset 20px 0 26px -14px rgba(40, 32, 20, 0.42),
      inset -3px 0 6px -3px rgba(60, 48, 30, 0.16);
  }

  /* Layered ivory fore-edges */
  .ab-block-fore-edge {
    position: absolute;
    top: 0;
    bottom: 0;
    width: var(--ab-block-depth);
    background-color: #e6dcc6;
    background-image:
      repeating-linear-gradient(
        90deg,
        #f2ead8 0px,
        #f2ead8 1px,
        #d6c8ae 1px,
        #d6c8ae 2px,
        #ebe1cc 2px,
        #ebe1cc 3.5px,
        #c9ba9e 3.5px,
        #c9ba9e 4.5px
      ),
      linear-gradient(
        180deg,
        rgba(50, 38, 22, 0.14) 0%,
        rgba(255, 252, 244, 0.1) 20%,
        rgba(50, 38, 22, 0.08) 78%,
        rgba(40, 30, 18, 0.22) 100%
      );
  }

  .ab-block-fore-edge--left {
    left: 0;
    transform-origin: left center;
    transform: rotateY(90deg);
    box-shadow: inset 0 0 10px rgba(32, 24, 14, 0.22);
  }

  .ab-block-fore-edge--right {
    right: 0;
    transform-origin: right center;
    transform: rotateY(-90deg);
    box-shadow: inset 0 0 10px rgba(32, 24, 14, 0.22);
  }

  /* Layered ivory foot-edges (bottom of page stack) */
  .ab-block-foot-edge {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: var(--ab-block-depth);
    transform-origin: bottom center;
    transform: rotateX(-90deg);
    background-color: #e4d8c0;
    background-image:
      repeating-linear-gradient(
        180deg,
        #f3ebd9 0px,
        #f3ebd9 1px,
        #d4c6ac 1px,
        #d4c6ac 2px,
        #eae0cb 2px,
        #eae0cb 3.5px,
        #c5b599 3.5px,
        #c5b599 4.5px
      );
  }

  .ab-block-foot-edge--left {
    box-shadow:
      inset -20px 0 18px -10px rgba(30, 22, 12, 0.44),
      inset 0 -3px 5px rgba(30, 22, 12, 0.2);
  }

  .ab-block-foot-edge--right {
    box-shadow:
      inset 20px 0 18px -10px rgba(30, 22, 12, 0.44),
      inset 0 -3px 5px rgba(30, 22, 12, 0.2);
  }

  /* Layered ivory head-edges (top of page stack) */
  .ab-block-head-edge {
    position: absolute;
    left: 0;
    right: 0;
    top: 0;
    height: var(--ab-block-depth);
    transform-origin: top center;
    transform: rotateX(90deg);
    background-color: #dfd2b8;
    background-image: repeating-linear-gradient(
      180deg,
      #ede4d0 0px,
      #ede4d0 1.2px,
      #ccbe9f 1.2px,
      #ccbe9f 2.4px
    );
  }

  /* Deep realistic inner spine gutter */
  .ab-gutter-crease {
    position: absolute;
    left: 50%;
    top: 13px;
    width: 12px;
    height: var(--ab-page-h);
    transform: translateX(-50%) translateZ(calc(var(--ab-block-depth) + 0.4px));
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0) 0%,
      rgba(36, 28, 18, 0.22) 32%,
      rgba(22, 16, 10, 0.46) 50%,
      rgba(36, 28, 18, 0.22) 68%,
      rgba(36, 28, 18, 0) 100%
    );
    pointer-events: none;
  }

  /* Cast shadows on static stacks while pages turn overhead */
  .ab-cast-shadow {
    position: absolute;
    inset: 0;
    pointer-events: none;
    opacity: 0;
    z-index: 3;
  }

  .ab-cast-shadow--right {
    background: linear-gradient(
      90deg,
      rgba(24, 18, 12, 0.34) 0%,
      rgba(24, 18, 12, 0.14) 38%,
      rgba(24, 18, 12, 0) 78%
    );
  }

  .ab-cast-shadow--left {
    background: linear-gradient(
      270deg,
      rgba(24, 18, 12, 0.34) 0%,
      rgba(24, 18, 12, 0.14) 42%,
      rgba(24, 18, 12, 0) 80%
    );
  }

  /* ==========================================================================
     Warm Monochrome Page Typography (Varied Line Lengths)
     ========================================================================== */

  .ab-page-content {
    position: relative;
    width: 100%;
    height: 100%;
    padding: 22px 24px 24px;
    display: flex;
    flex-direction: column;
    gap: 15px;
    box-sizing: border-box;
    z-index: 1;
  }

  .ab-page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 7px;
    border-bottom: 1px solid rgba(120, 105, 84, 0.24);
  }

  .ab-page-content--right .ab-page-header {
    flex-direction: row-reverse;
  }

  .ab-running-head {
    width: 44px;
    height: 2.5px;
    border-radius: 1px;
    background: rgba(92, 82, 68, 0.36);
  }

  .ab-page-number {
    font-family: ui-serif, Georgia, Cambria, 'Times New Roman', Times, serif;
    font-size: 9px;
    letter-spacing: 0.06em;
    color: rgba(74, 66, 54, 0.72);
  }

  .ab-chapter-bar {
    height: 5px;
    border-radius: 1.5px;
    background: rgba(58, 52, 44, 0.34);
    margin-bottom: 2px;
  }

  .ab-text-block {
    display: flex;
    flex-direction: column;
    gap: 6.5px;
  }

  .ab-line {
    display: block;
    height: 2.5px;
    border-radius: 1px;
    background: rgba(84, 75, 62, 0.27);
  }

  /* ==========================================================================
     3-Segment Curved 3D Turning Pages (Right-to-Left Progressive Bend)
     ========================================================================== */

  .ab-turning-layer {
    position: absolute;
    top: 13px;
    left: calc(50% + 0.5px);
    width: var(--ab-page-w);
    height: var(--ab-page-h);
    transform-style: preserve-3d;
    transform: translateZ(calc(var(--ab-block-depth) + 0.8px));
    pointer-events: none;
  }

  .ab-sheet {
    position: absolute;
    inset: 0;
    transform-origin: left center;
    transform-style: preserve-3d;
    will-change: transform, opacity;
    opacity: 0;
  }

  /* Nested hinged segments create genuine progressive paper curvature */
  .ab-seg {
    position: absolute;
    top: 0;
    height: 100%;
    transform-origin: left center;
    transform-style: preserve-3d;
    will-change: transform;
  }

  .ab-seg--inner {
    left: 0;
    width: 74px;
  }

  .ab-seg--mid {
    left: 73.5px;
    width: 74px;
  }

  .ab-seg--outer {
    left: 73.5px;
    width: 73px;
  }

  .ab-seg-face {
    position: absolute;
    inset: 0;
    backface-visibility: hidden;
    -webkit-backface-visibility: hidden;
    overflow: hidden;
    border-top: 1px solid #d5c8b0;
    border-bottom: 1px solid #d5c8b0;
    box-sizing: border-box;
  }

  .ab-seg-face--front {
    transform: rotateY(0deg);
  }

  .ab-seg-face--back {
    transform: rotateY(180deg);
  }

  /* Continuous ivory surface gradient split seamlessly across 3 segments */
  .ab-seg--inner > .ab-seg-face--front {
    background: linear-gradient(90deg, #c2b398 0%, #e4d8c1 28%, #f4eddd 100%);
  }

  .ab-seg--mid > .ab-seg-face--front {
    background: linear-gradient(90deg, #f4eddd 0%, #faf5e8 54%, #f6efe0 100%);
  }

  .ab-seg--outer > .ab-seg-face--front {
    border-right: 1px solid #d5c8b0;
    border-radius: 0 3px 3px 0;
    background: linear-gradient(90deg, #f6efe0 0%, #f1e9d7 76%, #e4d8c0 100%);
  }

  .ab-seg--inner > .ab-seg-face--back {
    background: linear-gradient(90deg, #f4eddd 0%, #e4d8c1 72%, #c2b398 100%);
  }

  .ab-seg--mid > .ab-seg-face--back {
    background: linear-gradient(90deg, #f6efe0 0%, #faf5e8 46%, #f4eddd 100%);
  }

  .ab-seg--outer > .ab-seg-face--back {
    border-left: 1px solid #d5c8b0;
    border-radius: 3px 0 0 3px;
    background: linear-gradient(90deg, #e4d8c0 0%, #f1e9d7 24%, #f6efe0 100%);
  }

  /* Full-width content windows aligned cleanly across the 3 curved segments */
  .ab-seg-window {
    position: absolute;
    top: 0;
    width: var(--ab-page-w);
    height: 100%;
    pointer-events: none;
  }

  .ab-seg--inner > .ab-seg-face--front .ab-seg-window { left: 0px; }
  .ab-seg--mid > .ab-seg-face--front .ab-seg-window { left: -73.5px; }
  .ab-seg--outer > .ab-seg-face--front .ab-seg-window { left: -147px; }

  .ab-seg--outer > .ab-seg-face--back .ab-seg-window { left: 0px; }
  .ab-seg--mid > .ab-seg-face--back .ab-seg-window { left: -73px; }
  .ab-seg--inner > .ab-seg-face--back .ab-seg-window { left: -146.5px; }

  /* Moving directional lighting & shadow gradients on both page faces */
  .ab-seg-shade {
    position: absolute;
    inset: 0;
    pointer-events: none;
    opacity: 0;
    z-index: 4;
  }

  .ab-seg--inner > .ab-seg-face--front .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.34) 0%,
      rgba(36, 28, 18, 0.16) 100%
    );
  }

  .ab-seg--mid > .ab-seg-face--front .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.16) 0%,
      rgba(255, 252, 245, 0.14) 48%,
      rgba(36, 28, 18, 0.08) 100%
    );
  }

  .ab-seg--outer > .ab-seg-face--front .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.08) 0%,
      rgba(36, 28, 18, 0.22) 100%
    );
  }

  .ab-seg--inner > .ab-seg-face--back .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.16) 0%,
      rgba(36, 28, 18, 0.34) 100%
    );
  }

  .ab-seg--mid > .ab-seg-face--back .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.08) 0%,
      rgba(255, 252, 245, 0.14) 52%,
      rgba(36, 28, 18, 0.16) 100%
    );
  }

  .ab-seg--outer > .ab-seg-face--back .ab-seg-shade {
    background: linear-gradient(
      90deg,
      rgba(36, 28, 18, 0.22) 0%,
      rgba(36, 28, 18, 0.08) 100%
    );
  }

  /* ==========================================================================
     Animation States (Idle / Playing / Paused)
     ========================================================================== */

  .ab-state--idle .ab-sheet,
  .ab-state--idle .ab-seg,
  .ab-state--idle .ab-seg-shade,
  .ab-state--idle .ab-cast-shadow {
    animation: none;
  }

  .ab-state--idle .ab-sheet {
    opacity: 0;
  }

  .ab-state--playing .ab-sheet,
  .ab-state--paused .ab-sheet {
    animation: abSheetTurn var(--ab-flip-duration) linear var(--ab-delay, 0s) infinite;
  }

  .ab-state--playing .ab-seg--mid,
  .ab-state--paused .ab-seg--mid {
    animation: abCurlMid var(--ab-flip-duration) linear var(--ab-delay, 0s) infinite;
  }

  .ab-state--playing .ab-seg--outer,
  .ab-state--paused .ab-seg--outer {
    animation: abCurlOuter var(--ab-flip-duration) linear var(--ab-delay, 0s) infinite;
  }

  .ab-state--playing .ab-seg-shade--front,
  .ab-state--paused .ab-seg-shade--front {
    animation: abFrontShade var(--ab-flip-duration) linear var(--ab-delay, 0s) infinite;
  }

  .ab-state--playing .ab-seg-shade--back,
  .ab-state--paused .ab-seg-shade--back {
    animation: abBackShade var(--ab-flip-duration) linear var(--ab-delay, 0s) infinite;
  }

  .ab-state--playing .ab-cast-shadow--right,
  .ab-state--paused .ab-cast-shadow--right {
    animation: abCastRight calc(var(--ab-flip-duration) / 5) ease-in-out infinite;
  }

  .ab-state--playing .ab-cast-shadow--left,
  .ab-state--paused .ab-cast-shadow--left {
    animation: abCastLeft calc(var(--ab-flip-duration) / 5) ease-in-out infinite;
  }

  .ab-state--playing .ab-sheet,
  .ab-state--playing .ab-seg,
  .ab-state--playing .ab-seg-shade,
  .ab-state--playing .ab-cast-shadow {
    animation-play-state: running;
  }

  .ab-state--paused .ab-sheet,
  .ab-state--paused .ab-seg,
  .ab-state--paused .ab-seg-shade,
  .ab-state--paused .ab-cast-shadow {
    animation-play-state: paused;
  }

  /* Natural acceleration off the right stack, graceful apex, soft settling on left */
  @keyframes abSheetTurn {
    0% {
      opacity: 0;
      transform: translateZ(0.2px) rotateY(0deg);
    }
    0.8% {
      opacity: 1;
      transform: translateZ(0.8px) rotateY(-3deg);
    }
    2.8% {
      opacity: 1;
      transform: translateZ(2.2px) rotateY(-18deg);
    }
    5.6% {
      opacity: 1;
      transform: translateZ(4.5px) rotateY(-50deg);
    }
    9.2% {
      opacity: 1;
      transform: translateZ(7.2px) rotateY(-92deg);
    }
    12.8% {
      opacity: 1;
      transform: translateZ(5.2px) rotateY(-136deg);
    }
    16% {
      opacity: 1;
      transform: translateZ(2.2px) rotateY(-166deg);
    }
    18% {
      opacity: 1;
      transform: translateZ(0.7px) rotateY(-178.5deg);
    }
    19% {
      opacity: 0;
      transform: translateZ(0.2px) rotateY(-180deg);
    }
    20% {
      opacity: 0;
      transform: translateZ(0.2px) rotateY(-180deg);
    }
    20%, 100% { opacity: 0; transform: translateZ(0.2px) rotateY(-180deg); }
  }

  /* Middle segment progressive bend */
  @keyframes abCurlMid {
    0%, 0.6% {
      transform: rotateY(0deg);
    }
    2.8% {
      transform: rotateY(calc(11deg * var(--ab-curl, 1)));
    }
    6% {
      transform: rotateY(calc(18deg * var(--ab-curl, 1)));
    }
    9.6% {
      transform: rotateY(calc(14deg * var(--ab-curl, 1)));
    }
    13.2% {
      transform: rotateY(calc(10deg * var(--ab-curl, 1)));
    }
    16.4% {
      transform: rotateY(calc(4deg * var(--ab-curl, 1)));
    }
    18.2%, 20% {
      transform: rotateY(0deg);
    }
    20%, 100% { transform: rotateY(0deg); }
  }

  /* Outer edge trails during lift, arches over spine, and gently uncurls on landing */
  @keyframes abCurlOuter {
    0%, 0.6% {
      transform: rotateY(0deg);
    }
    2.4% {
      transform: rotateY(calc(15deg * var(--ab-curl, 1)));
    }
    5.6% {
      transform: rotateY(calc(24deg * var(--ab-curl, 1)));
    }
    9.2% {
      transform: rotateY(calc(20deg * var(--ab-curl, 1)));
    }
    12.8% {
      transform: rotateY(calc(14deg * var(--ab-curl, 1)));
    }
    15.8% {
      transform: rotateY(calc(6deg * var(--ab-curl, 1)));
    }
    17.6% {
      transform: rotateY(calc(-2deg * var(--ab-curl, 1)));
    }
    18.6%, 20% {
      transform: rotateY(0deg);
    }
    20%, 100% { transform: rotateY(0deg); }
  }

  /* Directional shading shifts as each face rotates relative to overhead light */
  @keyframes abFrontShade {
    0%, 0.8% { opacity: 0.04; }
    4.8% { opacity: 0.34; }
    9% { opacity: 0.82; }
    10.4%, 20% { opacity: 0; }
    20%, 100% { opacity: 0; }
  }

  @keyframes abBackShade {
    0%, 8.8% { opacity: 0; }
    10% { opacity: 0.84; }
    13.6% { opacity: 0.38; }
    17.6% { opacity: 0.1; }
    19%, 20% { opacity: 0.04; }
    20%, 100% { opacity: 0.04; }
  }

  @keyframes abCastRight {
    0% { opacity: 0.12; }
    35% { opacity: 0.42; }
    75% { opacity: 0.2; }
    100% { opacity: 0.12; }
  }

  @keyframes abCastLeft {
    0% { opacity: 0.14; }
    45% { opacity: 0.44; }
    85% { opacity: 0.18; }
    100% { opacity: 0.14; }
  }

  @media (prefers-reduced-motion: reduce) {
    .ab-state--playing .ab-sheet,
    .ab-state--playing .ab-seg,
    .ab-state--playing .ab-seg-shade,
    .ab-state--playing .ab-cast-shadow {
      animation-duration: 8.8s;
    }
  }
`;

function PageContent({ pageNumber, align = 'left', variant = 0 }) {
  const layout = PAGE_LAYOUTS[variant % PAGE_LAYOUTS.length];

  return (
    <div className={`ab-page-content ab-page-content--${align}`} aria-hidden="true">
      <div className="ab-page-header">
        <span className="ab-running-head" />
        <span className="ab-page-number">{pageNumber}</span>
      </div>

      {layout.hasTitle && (
        <span
          className="ab-chapter-bar"
          style={{ width: `${layout.titleWidth}%` }}
        />
      )}

      {layout.blocks.map((lines, blockIndex) => (
        <div key={blockIndex} className="ab-text-block">
          {lines.map((widthPercent, lineIndex) => (
            <span
              key={lineIndex}
              className="ab-line"
              style={{ width: `${widthPercent}%` }}
            />
          ))}
        </div>
      ))}
    </div>
  );
}

export function MagicalShiningBook({ isPlaying = false, className = '' }) {
  const containerRef = useRef(null);
  const [hasStarted, setHasStarted] = useState(Boolean(isPlaying));
  const [scale, setScale] = useState(1);

  useEffect(() => {
    if (isPlaying && !hasStarted) {
      setHasStarted(true);
    }
  }, [isPlaying, hasStarted]);

  useEffect(() => {
    const element = containerRef.current;
    if (!element) return undefined;

    const updateScale = () => {
      const { clientWidth, clientHeight } = element;
      if (!clientWidth || !clientHeight) return;

      const baseWidth = 600;
      const baseHeight = 420;
      const nextScale = Math.min(
        1.12,
        Math.max(0.45, Math.min(clientWidth / baseWidth, clientHeight / baseHeight))
      );
      setScale(Number(nextScale.toFixed(3)));
    };

    updateScale();

    if (typeof ResizeObserver !== 'undefined') {
      const observer = new ResizeObserver(updateScale);
      observer.observe(element);
      return () => {
        observer.disconnect();
      };
    }

    window.addEventListener('resize', updateScale);
    return () => {
      window.removeEventListener('resize', updateScale);
    };
  }, []);

  const animationStateClass = !hasStarted
    ? 'ab-state--idle'
    : isPlaying
      ? 'ab-state--playing'
      : 'ab-state--paused';

  return (
    <div
      ref={containerRef}
      className={`ab-stage ${animationStateClass} ${className}`.trim()}
      role="img"
      aria-label={isPlaying ? '3D hardcover book flipping pages' : '3D hardcover book resting open'}
    >
      <style>{ANIMATED_BOOK_STYLES}</style>

      <div className="ab-scaler" style={{ '--ab-scale': scale }}>
        <div className="ab-book">
          {/* Grounded Multi-Layer Surface Shadows */}
          <div className="ab-ambient-shadow" aria-hidden="true" />
          <div className="ab-contact-shadow" aria-hidden="true" />

          {/* Left Hardcover Board (Front Cover with Subtle Embossed BUDDY Logo & Hinge) */}
          <div className="ab-cover ab-cover--left" aria-hidden="true">
            <div className="ab-cover-frame" />
            <div className="ab-cover-hinge ab-cover-hinge--left" />
            <div className="ab-front-emboss">
              <span className="ab-emboss-rule" />
              <span className="ab-emboss-text">BUDDY</span>
              <span className="ab-emboss-rule" />
            </div>
            <div className="ab-cover-edge ab-cover-edge--front" />
            <div className="ab-cover-edge ab-cover-edge--top" />
            <div className="ab-cover-edge ab-cover-edge--side-left" />
          </div>

          {/* Right Hardcover Board (Back Cover with Hinge) */}
          <div className="ab-cover ab-cover--right" aria-hidden="true">
            <div className="ab-cover-frame" />
            <div className="ab-cover-hinge ab-cover-hinge--right" />
            <div className="ab-cover-edge ab-cover-edge--front" />
            <div className="ab-cover-edge ab-cover-edge--top" />
            <div className="ab-cover-edge ab-cover-edge--side-right" />
          </div>

          {/* Curved Physical Spine with Woven Endbands */}
          <div className="ab-spine" aria-hidden="true">
            <div className="ab-endband ab-endband--top" />
            <span className="ab-spine-rib" />
            <span className="ab-spine-rib" />
            <span className="ab-spine-rib" />
            <span className="ab-spine-rib" />
            <div className="ab-endband ab-endband--bottom" />
            <div className="ab-spine-cap" />
          </div>

          {/* Stationary Blue Fabric Bookmark Ribbon */}
          <div className="ab-bookmark-wrap" aria-hidden="true">
            <div className="ab-bookmark-shadow" />
            <div className="ab-bookmark" />
          </div>

          {/* Left Warm Ivory Static Page Block */}
          <div className="ab-block ab-block--left" aria-hidden="true">
            <div className="ab-block-surface ab-block-surface--left">
              <PageContent pageNumber={14} align="left" variant={0} />
              <div className="ab-cast-shadow ab-cast-shadow--left" />
            </div>
            <div className="ab-block-fore-edge ab-block-fore-edge--left" />
            <div className="ab-block-foot-edge ab-block-foot-edge--left" />
            <div className="ab-block-head-edge" />
          </div>

          {/* Right Warm Ivory Static Page Block */}
          <div className="ab-block ab-block--right" aria-hidden="true">
            <div className="ab-block-surface ab-block-surface--right">
              <PageContent pageNumber={15} align="right" variant={1} />
              <div className="ab-cast-shadow ab-cast-shadow--right" />
            </div>
            <div className="ab-block-fore-edge ab-block-fore-edge--right" />
            <div className="ab-block-foot-edge ab-block-foot-edge--right" />
            <div className="ab-block-head-edge" />
          </div>

          {/* Deep Inner Spine Gutter */}
          <div className="ab-gutter-crease" aria-hidden="true" />

          {/* 3-Segment Curved Turning Pages Layer (Right-to-Left) */}
          <div className="ab-turning-layer" aria-hidden="true">
            {FLIPPING_PAGES.map((page) => (
              <div
                key={page.id}
                className="ab-sheet"
                style={{ '--ab-delay': `${page.delay}s`, '--ab-curl': page.curl }}
              >
                <div className="ab-seg ab-seg--inner">
                  <div className="ab-seg-face ab-seg-face--front">
                    <div className="ab-seg-window">
                      <PageContent
                        pageNumber={page.frontPage}
                        align="right"
                        variant={page.frontVariant}
                      />
                    </div>
                    <div className="ab-seg-shade ab-seg-shade--front" />
                  </div>
                  <div className="ab-seg-face ab-seg-face--back">
                    <div className="ab-seg-window">
                      <PageContent
                        pageNumber={page.backPage}
                        align="left"
                        variant={page.backVariant}
                      />
                    </div>
                    <div className="ab-seg-shade ab-seg-shade--back" />
                  </div>

                  <div className="ab-seg ab-seg--mid">
                    <div className="ab-seg-face ab-seg-face--front">
                      <div className="ab-seg-window">
                        <PageContent
                          pageNumber={page.frontPage}
                          align="right"
                          variant={page.frontVariant}
                        />
                      </div>
                      <div className="ab-seg-shade ab-seg-shade--front" />
                    </div>
                    <div className="ab-seg-face ab-seg-face--back">
                      <div className="ab-seg-window">
                        <PageContent
                          pageNumber={page.backPage}
                          align="left"
                          variant={page.backVariant}
                        />
                      </div>
                      <div className="ab-seg-shade ab-seg-shade--back" />
                    </div>

                    <div className="ab-seg ab-seg--outer">
                      <div className="ab-seg-face ab-seg-face--front">
                        <div className="ab-seg-window">
                          <PageContent
                            pageNumber={page.frontPage}
                            align="right"
                            variant={page.frontVariant}
                          />
                        </div>
                        <div className="ab-seg-shade ab-seg-shade--front" />
                      </div>
                      <div className="ab-seg-face ab-seg-face--back">
                        <div className="ab-seg-window">
                          <PageContent
                            pageNumber={page.backPage}
                            align="left"
                            variant={page.backVariant}
                          />
                        </div>
                        <div className="ab-seg-shade ab-seg-shade--back" />
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export default MagicalShiningBook;
