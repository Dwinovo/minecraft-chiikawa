package com.dwinovo.chiikawa.pack;

/**
 * One line about a kind's files.
 *
 * @param broken whether something is broken or missing, rather than only suspicious
 * @param text the line, without the kind's log prefix
 */
record Message(boolean broken, String text) {
    static Message error(String text) {
        return new Message(true, text);
    }

    static Message warning(String text) {
        return new Message(false, text);
    }
}
