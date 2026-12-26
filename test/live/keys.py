#!/usr/bin/env python3
"""Real key presses for the test game's virtual display (ImGui does not see the modifiers of the probe's "key").

keys.py key ctrl+a | type words | hold ctrl | free ctrl | wait 300 ...
XD = display (default :99)
"""
import ctypes
import glob
import os
import sys
import time

MODIFIERS = {'ctrl': 'Control_L', 'shift': 'Shift_L', 'alt': 'Alt_L', 'altgr': 'ISO_Level3_Shift'}
NAMES = {' ': 'space', '.': 'period', ',': 'comma', '/': 'slash', '-': 'minus', '@': 'at', '?': 'question', ':': 'colon',
         '!': 'exclam', '_': 'underscore'}
SHIFTED = set('@?:!_ABCDEFGHIJKLMNOPQRSTUVWXYZ')


def connect():
    """xvfb-run keeps the display's password in a folder of its own; the newest one belongs to the running game."""
    os.environ['XAUTHORITY'] = max(glob.glob('/tmp/xvfb-run.*/Xauthority'), key=os.path.getmtime)
    os.environ['DISPLAY'] = os.environ.get('XD', ':99')
    x, test = ctypes.CDLL('libX11.so.6'), ctypes.CDLL('libXtst.so.6')
    x.XOpenDisplay.restype = ctypes.c_void_p
    x.XStringToKeysym.restype = ctypes.c_ulong
    x.XKeysymToKeycode.argtypes = [ctypes.c_void_p, ctypes.c_ulong]
    x.XKeysymToKeycode.restype = ctypes.c_ubyte
    x.XSync.argtypes = [ctypes.c_void_p, ctypes.c_int]
    test.XTestFakeKeyEvent.argtypes = [ctypes.c_void_p, ctypes.c_uint, ctypes.c_int, ctypes.c_ulong]
    display = x.XOpenDisplay(None)
    if not display:
        sys.exit('no display')

    def key(name, down):
        code = x.XKeysymToKeycode(display, x.XStringToKeysym(MODIFIERS.get(name, name).encode()))
        test.XTestFakeKeyEvent(display, code, down, 0)
        x.XSync(display, 0)
        time.sleep(0.03)

    return key


def press(key, combination):
    *held, last = combination.split('+')
    for m in held:
        key(m, 1)
    key(last, 1)
    time.sleep(0.04)
    key(last, 0)
    for m in reversed(held):
        key(m, 0)


def main(words):
    key = connect()
    for what, value in zip(words[::2], words[1::2]):
        if what == 'key':
            press(key, value)
        elif what in ('hold', 'free'):
            key(value, what == 'hold')
        elif what == 'wait':
            time.sleep(int(value) / 1000)
        elif what == 'type':
            for c in value:
                press(key, ('shift+' if c in SHIFTED else '') + NAMES.get(c, c))
        else:
            sys.exit('unknown: ' + what)


if __name__ == '__main__':
    main(sys.argv[1:])
