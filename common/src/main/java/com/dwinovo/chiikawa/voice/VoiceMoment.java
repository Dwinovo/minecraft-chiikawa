package com.dwinovo.chiikawa.voice;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The moments a pet may say something at (design 0.1.1, section 3.2). Each is a place in
 * the game that already reacts to what happened: a pet says its line where it jumps for
 * joy or winces.
 */
public enum VoiceMoment implements StringRepresentable {
    /** Tamed. */
    TAME,
    /** Hurt, and still standing. */
    HURT,
    /** Setting off to fight something. */
    HUNT,
    /** Paid for a finished slip. */
    PAID,
    /** Bought something at a shop. */
    SHOP,
    /** Handed its owner a present. */
    GIFT,
    /** Back from a doll on a cake. */
    REVIVE,
    /** Pottering about with nothing to do; rolled every tick, as vanilla rolls an ambient sound. */
    IDLE,
    /** Clinging on to another pet (the scenes of pets meeting pets, design 0.1.1, section 5). */
    CLING,
    /** Being clung on to. */
    CLUNG_TO,
    /** Let go of at the end of a scene without what it wanted — Momonga, never praised, wants comforting. */
    TURNED_DOWN,
    /** Greeting a friend the crab way. */
    CRAB_GREETING,
    /** Handing another pet something to eat. */
    TREAT,
    /** Being handed something to eat. */
    TREATED,
    /** Being congratulated with a present. */
    CONGRATULATED,
    /** Being brought a coffee after the weeding. */
    GIVEN_COFFEE,
    /** Listening to Hachiware play: as it sits down, and now and then as it claps along. */
    LISTEN,
    /**
     * Hearing it passed a licence exam, at its desk the morning after, or wherever it is if
     * the desk is gone.
     */
    EXAM_PASS,
    /** Hearing it failed one. */
    EXAM_FAIL,
    /** Heard its owner whistle it over. */
    WHISTLE,
    /** Pressing the shutter: Hachiware taking a photo. */
    PHOTO,
    /** Being the one a photo is taken of, as the shutter goes. */
    PHOTOGRAPHED,
    /** Hurt by something it does not fight, and running from it: Chiikawa cries, Usagi yells, Rakko takes it on the chin. */
    SCARED,
    /**
     * Short of something its work needs and with its owner by to hear it, as a remark: the line has a place for what it is short
     * of, which the pet's game puts in. Hachiware says {@link #TROUBLE} instead.
     */
    MISSING,
    /** Short of something its work needs, Hachiware's way: it trusts that something will turn up. */
    TROUBLE,
    /** Drowsy at dusk or at night, with its owner by to hear it, as a remark: a yawn. */
    SLEEPY,
    /** Usagi in one of its fits, yelling its nonsense as it runs about. */
    FRENZY,
    /** Momonga asking its owner to say how cute it is. */
    PRAISE_ME,
    /** Kurimanju letting out the breath of a drink well drunk. */
    SIGH,
    /** Kurimanju handing someone who has just finished their work a coffee. */
    OFFER_COFFEE,
    /** Rakko caught looking at something sweet. */
    SWEETS,
    /** Shisa welcoming its owner back, politely. */
    GREET;

    public static final Codec<VoiceMoment> CODEC = StringRepresentable.fromEnum(VoiceMoment::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
