package com.killclaude.rooms.content.fine_print;

import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;

/** The Ghostwriter alone on a bare court ({@link LastPage}), for as long as the land's own castle can't be folded down yet. */
@PlaygroundStation
public final class LastPageStation extends BasicStation {
    public LastPageStation() {
        super("last_page", "THE GHOSTWRITER", District.WORLDS, 10 + 10 * Layers.ALL.size() + 2, PaperBlocks.CARD_BLACK.get());
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("ghostwriter", "The Ghostwriter", "on a bare court", "killclaude run court ghostwriter"),
                StationButton.command("ghostwriter_again", "Again", "the last one", "killclaude run again"));
    }
}
