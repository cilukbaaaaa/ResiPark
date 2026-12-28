/**
 * Lightweight ISO/IEC 18004 QR Code SVG Generator (Pure JavaScript, Offline-Ready)
 * Supports Byte Mode (UTF-8), Error Correction Level M, Auto Version 1..10.
 * Used by ResiPark Gate IN E-Ticket module.
 */
(function (global) {
    'use strict';

    // GF(256) log / exp tables with primitive polynomial 0x11d
    const EXP_TABLE = new Array(512);
    const LOG_TABLE = new Array(256);
    (function initGalois() {
        let x = 1;
        for (let i = 0; i < 255; i++) {
            EXP_TABLE[i] = x;
            LOG_TABLE[x] = i;
            x <<= 1;
            if (x & 0x100) x ^= 0x11d;
        }
        for (let i = 255; i < 512; i++) {
            EXP_TABLE[i] = EXP_TABLE[i - 255];
        }
    })();

    function gfMul(a, b) {
        if (a === 0 || b === 0) return 0;
        return EXP_TABLE[LOG_TABLE[a] + LOG_TABLE[b]];
    }

    function rsGeneratorPoly(ecCount) {
        let poly = [1];
        for (let i = 0; i < ecCount; i++) {
            const next = new Array(poly.length + 1).fill(0);
            const factor = EXP_TABLE[i];
            for (let j = 0; j < poly.length; j++) {
                next[j] ^= poly[j];
                next[j + 1] ^= gfMul(poly[j], factor);
            }
            poly = next;
        }
        return poly;
    }

    function rsComputeRemainder(data, ecCount) {
        const gen = rsGeneratorPoly(ecCount);
        const res = new Array(ecCount).fill(0);
        for (let i = 0; i < data.length; i++) {
            const factor = data[i] ^ res[0];
            res.shift();
            res.push(0);
            if (factor !== 0) {
                for (let j = 0; j < ecCount; j++) {
                    res[j] ^= gfMul(gen[j + 1], factor);
                }
            }
        }
        return res;
    }

    // Version 1..10 specifications for ECC Level M:
    // [totalDataCodewords, ecPerBlock, blocksGroup1, dataPerBlockG1, blocksGroup2, dataPerBlockG2, alignmentCoords]
    const VERSION_SPECS_M = [
        null,
        [16, 10, 1, 16, 0, 0, []],                  // V1  (21x21)
        [28, 16, 1, 28, 0, 0, [6, 18]],             // V2  (25x25)
        [44, 26, 1, 44, 0, 0, [6, 22]],             // V3  (29x29)
        [64, 18, 2, 32, 0, 0, [6, 26]],             // V4  (33x33)
        [86, 24, 2, 43, 0, 0, [6, 30]],             // V5  (37x37)
        [108, 16, 4, 27, 0, 0, [6, 34]],            // V6  (41x41)
        [124, 18, 4, 31, 0, 0, [6, 22, 38]],        // V7  (45x45)
        [154, 22, 2, 38, 2, 39, [6, 24, 42]],       // V8  (49x49)
        [182, 22, 3, 36, 2, 37, [6, 26, 46]],       // V9  (53x53)
        [216, 26, 4, 43, 1, 44, [6, 28, 50]]        // V10 (57x57)
    ];

    function utf8Bytes(str) {
        if (typeof TextEncoder !== 'undefined') {
            return Array.from(new TextEncoder().encode(str));
        }
        const out = [];
        for (let i = 0; i < str.length; i++) {
            const c = str.charCodeAt(i);
            if (c < 128) out.push(c);
            else if (c < 2048) out.push((c >> 6) | 192, (c & 63) | 128);
            else out.push((c >> 12) | 224, ((c >> 6) & 63) | 128, (c & 63) | 128);
        }
        return out;
    }

    function chooseVersion(byteLen) {
        for (let v = 1; v < VERSION_SPECS_M.length; v++) {
            const totalDataBytes = VERSION_SPECS_M[v][0];
            const countBits = v < 10 ? 8 : 16;
            const neededBits = 4 + countBits + byteLen * 8;
            if (neededBits <= totalDataBytes * 8) {
                return v;
            }
        }
        throw new Error('Payload QR terlalu panjang.');
    }

    function encodeDataCodewords(bytes, version) {
        const spec = VERSION_SPECS_M[version];
        const totalData = spec[0];
        const bits = [];

        function pushBits(val, len) {
            for (let i = len - 1; i >= 0; i--) {
                bits.push((val >>> i) & 1);
            }
        }

        // Mode indicator: 0100 (Byte mode)
        pushBits(0b0100, 4);
        pushBits(bytes.length, version < 10 ? 8 : 16);
        for (let i = 0; i < bytes.length; i++) {
            pushBits(bytes[i], 8);
        }

        const maxBits = totalData * 8;
        // Terminator (up to 4 zero bits)
        for (let i = 0; i < 4 && bits.length < maxBits; i++) {
            bits.push(0);
        }
        while (bits.length % 8 !== 0) {
            bits.push(0);
        }

        const codewords = [];
        for (let i = 0; i < bits.length; i += 8) {
            let b = 0;
            for (let j = 0; j < 8; j++) {
                b = (b << 1) | bits[i + j];
            }
            codewords.push(b);
        }

        const padBytes = [0xec, 0x11];
        let padIdx = 0;
        while (codewords.length < totalData) {
            codewords.push(padBytes[padIdx % 2]);
            padIdx++;
        }

        // Split into RS blocks and interleave
        const [, ecPerBlock, g1Blocks, g1Data, g2Blocks, g2Data] = spec;
        const dataBlocks = [];
        const ecBlocks = [];
        let offset = 0;

        for (let b = 0; b < g1Blocks; b++) {
            const slice = codewords.slice(offset, offset + g1Data);
            offset += g1Data;
            dataBlocks.push(slice);
            ecBlocks.push(rsComputeRemainder(slice, ecPerBlock));
        }
        for (let b = 0; b < g2Blocks; b++) {
            const slice = codewords.slice(offset, offset + g2Data);
            offset += g2Data;
            dataBlocks.push(slice);
            ecBlocks.push(rsComputeRemainder(slice, ecPerBlock));
        }

        const result = [];
        const maxDataLen = Math.max(g1Data, g2Data);
        for (let i = 0; i < maxDataLen; i++) {
            for (let b = 0; b < dataBlocks.length; b++) {
                if (i < dataBlocks[b].length) result.push(dataBlocks[b][i]);
            }
        }
        for (let i = 0; i < ecPerBlock; i++) {
            for (let b = 0; b < ecBlocks.length; b++) {
                result.push(ecBlocks[b][i]);
            }
        }
        return result;
    }

    function bchFormatBits(ecBits2, maskPattern3) {
        const data = (ecBits2 << 3) | maskPattern3;
        let rem = data << 10;
        for (let i = 14; i >= 10; i--) {
            if ((rem >>> i) & 1) {
                rem ^= (0x537 << (i - 10));
            }
        }
        return ((data << 10) | rem) ^ 0x5412;
    }

    function bchVersionBits(version) {
        let rem = version << 12;
        for (let i = 17; i >= 12; i--) {
            if ((rem >>> i) & 1) {
                rem ^= (0x1f25 << (i - 12));
            }
        }
        return (version << 12) | rem;
    }

    function buildMatrix(text) {
        const bytes = utf8Bytes(String(text || ''));
        const version = chooseVersion(bytes.length);
        const size = version * 4 + 17;
        const codewords = encodeDataCodewords(bytes, version);

        const modules = Array.from({ length: size }, () => new Array(size).fill(false));
        const isFunction = Array.from({ length: size }, () => new Array(size).fill(false));

        function setFunc(r, c, dark) {
            if (r >= 0 && r < size && c >= 0 && c < size) {
                modules[r][c] = dark;
                isFunction[r][c] = true;
            }
        }

        // Finder patterns + separators
        function drawFinder(top, left) {
            for (let dr = -1; dr <= 7; dr++) {
                for (let dc = -1; dc <= 7; dc++) {
                    const r = top + dr;
                    const c = left + dc;
                    if (r < 0 || r >= size || c < 0 || c >= size) continue;
                    const inOuter = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
                    const dark = inOuter && (
                        dr === 0 || dr === 6 || dc === 0 || dc === 6 ||
                        (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4)
                    );
                    setFunc(r, c, dark);
                }
            }
        }
        drawFinder(0, 0);
        drawFinder(0, size - 7);
        drawFinder(size - 7, 0);

        // Timing patterns
        for (let i = 8; i < size - 8; i++) {
            setFunc(6, i, i % 2 === 0);
            setFunc(i, 6, i % 2 === 0);
        }

        // Alignment patterns
        const coords = VERSION_SPECS_M[version][6];
        for (let i = 0; i < coords.length; i++) {
            for (let j = 0; j < coords.length; j++) {
                const cr = coords[i];
                const cc = coords[j];
                if ((i === 0 && (j === 0 || j === coords.length - 1)) || (i === coords.length - 1 && j === 0)) continue;
                for (let dr = -2; dr <= 2; dr++) {
                    for (let dc = -2; dc <= 2; dc++) {
                        const dist = Math.max(Math.abs(dr), Math.abs(dc));
                        setFunc(cr + dr, cc + dc, dist !== 1);
                    }
                }
            }
        }

        // Reserve format information areas + dark module
        for (let i = 0; i <= 8; i++) {
            if (i !== 6) {
                setFunc(8, i, false);
                setFunc(i, 8, false);
            }
        }
        for (let i = size - 8; i < size; i++) {
            setFunc(8, i, false);
            setFunc(i, 8, false);
        }
        setFunc(size - 8, 8, true); // Dark module

        // Version information (for version >= 7)
        if (version >= 7) {
            const vBits = bchVersionBits(version);
            for (let i = 0; i < 18; i++) {
                const bit = ((vBits >>> i) & 1) === 1;
                const a = size - 11 + (i % 3);
                const b = Math.floor(i / 3);
                setFunc(b, a, bit);
                setFunc(a, b, bit);
            }
        }

        // Place data bits in zig-zag columns
        let bitIdx = 0;
        const totalBits = codewords.length * 8;
        let upward = true;
        for (let right = size - 1; right >= 1; right -= 2) {
            if (right === 6) right = 5;
            for (let vert = 0; vert < size; vert++) {
                const r = upward ? (size - 1 - vert) : vert;
                for (let dx = 0; dx < 2; dx++) {
                    const c = right - dx;
                    if (!isFunction[r][c]) {
                        let dark = false;
                        if (bitIdx < totalBits) {
                            dark = ((codewords[bitIdx >>> 3] >>> (7 - (bitIdx & 7))) & 1) === 1;
                            bitIdx++;
                        }
                        modules[r][c] = dark;
                    }
                }
            }
            upward = !upward;
        }

        // Evaluate all 8 masks and choose lowest penalty
        const maskFns = [
            (r, c) => (r + c) % 2 === 0,
            (r) => r % 2 === 0,
            (r, c) => c % 3 === 0,
            (r, c) => (r + c) % 3 === 0,
            (r, c) => (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0,
            (r, c) => ((r * c) % 2 + (r * c) % 3) === 0,
            (r, c) => (((r * c) % 2 + (r * c) % 3) % 2) === 0,
            (r, c) => (((r + c) % 2 + (r * c) % 3) % 2) === 0
        ];

        function applyFormat(mat, maskId) {
            // ECC Level M => 00 (in QR spec: L=01, M=00, Q=11, H=10)
            const fmt = bchFormatBits(0b00, maskId);
            for (let i = 0; i <= 5; i++) mat[i][8] = ((fmt >>> i) & 1) === 1;
            mat[7][8] = ((fmt >>> 6) & 1) === 1;
            mat[8][8] = ((fmt >>> 7) & 1) === 1;
            mat[8][7] = ((fmt >>> 8) & 1) === 1;
            for (let i = 9; i < 15; i++) mat[8][14 - i] = ((fmt >>> i) & 1) === 1;

            for (let i = 0; i < 8; i++) mat[8][size - 1 - i] = ((fmt >>> i) & 1) === 1;
            for (let i = 8; i < 15; i++) mat[size - 15 + i][8] = ((fmt >>> i) & 1) === 1;
            mat[size - 8][8] = true;
        }

        function penaltyScore(mat) {
            let score = 0;
            // Rule 1: consecutive modules in row/col
            for (let r = 0; r < size; r++) {
                let run = 1;
                for (let c = 1; c < size; c++) {
                    if (mat[r][c] === mat[r][c - 1]) {
                        run++;
                        if (run === 5) score += 3;
                        else if (run > 5) score += 1;
                    } else run = 1;
                }
            }
            for (let c = 0; c < size; c++) {
                let run = 1;
                for (let r = 1; r < size; r++) {
                    if (mat[r][c] === mat[r - 1][c]) {
                        run++;
                        if (run === 5) score += 3;
                        else if (run > 5) score += 1;
                    } else run = 1;
                }
            }
            // Rule 2: 2x2 blocks
            for (let r = 0; r < size - 1; r++) {
                for (let c = 0; c < size - 1; c++) {
                    const v = mat[r][c];
                    if (v === mat[r][c + 1] && v === mat[r + 1][c] && v === mat[r + 1][c + 1]) {
                        score += 3;
                    }
                }
            }
            // Rule 4: dark ratio
            let darkCount = 0;
            for (let r = 0; r < size; r++) {
                for (let c = 0; c < size; c++) {
                    if (mat[r][c]) darkCount++;
                }
            }
            const pct = (darkCount * 100) / (size * size);
            score += Math.floor(Math.abs(pct - 50) / 5) * 10;
            return score;
        }

        let bestMatrix = null;
        let bestScore = Infinity;

        for (let m = 0; m < 8; m++) {
            const candidate = modules.map(row => row.slice());
            const fn = maskFns[m];
            for (let r = 0; r < size; r++) {
                for (let c = 0; c < size; c++) {
                    if (!isFunction[r][c] && fn(r, c)) {
                        candidate[r][c] = !candidate[r][c];
                    }
                }
            }
            applyFormat(candidate, m);
            const sc = penaltyScore(candidate);
            if (sc < bestScore) {
                bestScore = sc;
                bestMatrix = candidate;
            }
        }

        return bestMatrix;
    }

    function createSvg(text, pixelSize) {
        const sizePx = pixelSize || 168;
        const matrix = buildMatrix(text);
        const n = matrix.length;
        const quiet = 4;
        const total = n + quiet * 2;
        const parts = [];

        for (let r = 0; r < n; r++) {
            for (let c = 0; c < n; c++) {
                if (matrix[r][c]) {
                    parts.push(`M${c + quiet},${r + quiet}h1v1h-1z`);
                }
            }
        }

        return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${total} ${total}" width="${sizePx}" height="${sizePx}" shape-rendering="crispEdges" role="img" aria-label="QR Code E-Ticket">`
            + `<rect width="100%" height="100%" fill="#ffffff"/>`
            + `<path d="${parts.join('')}" fill="#0f172a"/>`
            + `</svg>`;
    }

    global.ResiParkQR = {
        buildMatrix: buildMatrix,
        createSvg: createSvg
    };
})(window);
