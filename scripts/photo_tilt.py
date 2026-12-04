# -*- coding: utf-8 -*-
"""photo_tilt.py：竖线倾斜检测（OpenCV Hough），供选图脚本复用。"""
import math

import cv2
import numpy as np


def tilt_degrees(img):
    """近竖直线段相对竖直方向的长度加权中位偏角；值越大越歪。"""
    gray = cv2.cvtColor(np.asarray(img), cv2.COLOR_RGB2GRAY)
    edges = cv2.Canny(gray, 60, 160)
    lines = cv2.HoughLinesP(edges, 1, np.pi / 360, 80, minLineLength=img.height // 6, maxLineGap=6)
    if lines is None:
        return 0.0, 0
    devs, weights = [], []
    for x1, y1, x2, y2 in np.asarray(lines).reshape(-1, 4):
        dx, dy = x2 - x1, y2 - y1
        angle = math.degrees(math.atan2(abs(dx), abs(dy)))
        if angle < 15:
            devs.append(angle)
            weights.append(math.hypot(dx, dy))
    if not devs:
        return 0.0, 0
    order = np.argsort(devs)
    cum = np.cumsum(np.array(weights)[order])
    return float(np.array(devs)[order][np.searchsorted(cum, cum[-1] / 2)]), len(devs)

