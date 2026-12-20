package local.rumbletv;

/** Filters UI-local reads only; the player's playback queue is never changed. */
public final class PlayerUi {
    private PlayerUi() {}

    // Filled with a typed RumblePlayList.type field read by the TV patch.
    public static Enum<?> playlistType(Object playlist) { return null; }

    public static Object visiblePlaylist(Object playlist) {
        if (playlist == null || !RuntimeSettings.hideRelatedEnabled()) return playlist;
        Enum<?> type = playlistType(playlist);
        return type != null && "UpNext".equals(type.name()) ? null : playlist;
    }
}
