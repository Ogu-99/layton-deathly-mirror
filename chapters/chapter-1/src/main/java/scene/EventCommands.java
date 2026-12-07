package scene;

import c.AudioPlayer;
import c.EventScript;
import c.GameCanvas;
import c.ResourceArchive;
import c.SceneGraph;
import c.VibrationController;

/**
 * Starts the presentation of each command that EventScript has decoded.
 *
 * {@link #present} returns the event state that should follow the
 * command. Room, progress and branch commands have no presentation here.
 * ChangeLAni has none either.
 *
 * A skipped branch or case leaves the opcode where skipping stopped, such
 * as {@code endif}. Of those names only {@code endChoice} has an effect. A
 * Case that skips to endChoice therefore starts closing the menu before
 * endChoice itself runs.
 */
final class EventCommands {
    /** The command finished at once. Run the next one. */
    static final int KEEP_STATE = -1;

    /** LoadData failed. The scene returns false from its update. */
    static final int LOAD_FAILED = -2;

    private final EventBackdrop backdrop;
    private final EventSprites sprites;
    private final EventShake shake;
    private final EventDialogue dialogue;
    private final EventInfoWindow infoWindow;
    private final EventChoiceMenu choiceMenu;

    EventCommands(
        EventBackdrop backdrop,
        EventSprites sprites,
        EventShake shake,
        EventDialogue dialogue,
        EventInfoWindow infoWindow,
        EventChoiceMenu choiceMenu
    ) {
        this.backdrop = backdrop;
        this.sprites = sprites;
        this.shake = shake;
        this.dialogue = dialogue;
        this.infoWindow = infoWindow;
        this.choiceMenu = choiceMenu;
    }

    /**
     * Present the latest command and return the next state or a sentinel.
     *
     * @param noScriptLoadedYet true while no event script has loaded since
     *     startup. SetBG then also hides the opening portraits.
     */
    int present(EventScript script, GameCanvas game, boolean noScriptLoadedYet) {
        if (this.presentSpriteCommand(script, game.sceneGraph)) {
            return KEEP_STATE;
        }

        switch (script.opcode) {
            case "FadeIn":
                game.sceneGraph.startTimedFade(1, script.frameCount);
                return EventScene.STATE_SCREEN_FADE;
            case "FadeOut":
                game.sceneGraph.startTimedFade(0, script.frameCount);
                return EventScene.STATE_SCREEN_FADE;
            case "Wait":
                return EventScene.STATE_WAIT;
            case "KeyWait":
                return EventScene.STATE_KEY_WAIT;
            case "Shake":
                this.shake.startShake(this.backdrop.background(), this.sprites, script.targetId, script.frameCount);
                return EventScene.STATE_SHAKE;
            case "ShakeBG":
                this.shake.startBackgroundShake(this.backdrop.background(), script.frameCount);
                return EventScene.STATE_SHAKE;
            case "ShakeSP":
                this.shake.startSpriteShake(this.sprites, script.targetId, script.frameCount);
                return EventScene.STATE_SHAKE;
            case "ShakeALL":
                if (this.shake.startShakeAll(this.sprites, script.frameCount)) {
                    return EventScene.STATE_SHAKE_ALL;
                }
                return KEEP_STATE;
            case "Vibe":
                VibrationController.start(script.frameCount);
                return KEEP_STATE;
            case "SetBG":
                this.backdrop.show(script.targetId);
                if (noScriptLoadedYet) {
                    this.sprites.hideOpeningPortraits();
                }
                return KEEP_STATE;
            default:
                return this.presentOtherCommand(script, game);
        }
    }

    /** Present a sprite command. Return false for any other opcode. */
    private boolean presentSpriteCommand(EventScript script, SceneGraph graph) {
        switch (script.opcode) {
            case "ObjFadeIn":
            case "ObjFadeOut":
                this.fadeObject(script.targetId, script.objectIndex, fadeDirection(script), script.frameCount);
                return true;
            case "SpFadeIn":
            case "SpFadeOut":
                this.fadeCharacter(script.targetId, fadeDirection(script), script.frameCount);
                return true;
            case "PluralIn":
            case "PluralOut":
                for (int i = 0; i < script.pluralTargetIds.length; i++) {
                    this.fadeCharacter(script.pluralTargetIds[i], fadeDirection(script), script.frameCount);
                }
                return true;
            case "AddObject":
                this.sprites.addObject(script, graph, this.backdrop.resources());
                return true;
            case "AddSprite":
                this.sprites.addSprite(script, graph, this.backdrop.resources());
                return true;
            case "ChangeAni":
                this.sprites.changeAnimation(script.targetId, script.animationIndex);
                return true;
            case "reverseSP":
                this.sprites.toggleFlip(script.targetId);
                return true;
            default:
                return false;
        }
    }

    /** Return 1 for the fade-in opcodes and 0 for the fade-out ones. */
    private static int fadeDirection(EventScript script) {
        return script.opcode.endsWith("In") ? 1 : 0;
    }

    /**
     * Fade one bundle object without its child nodes. A character fade
     * also fades the children of the character node.
     */
    private void fadeObject(int characterId, int objectIndex, int direction, int frames) {
        int slot = this.sprites.find(characterId, objectIndex);
        if (slot >= 0) {
            this.sprites.get(slot).startTimedFade(direction, frames);
        }
    }

    private void fadeCharacter(int characterId, int direction, int frames) {
        int slot = this.sprites.find(characterId);
        if (slot >= 0) {
            this.sprites.get(slot).startTimedFadeWithChildren(direction, frames);
        }
    }

    private int presentOtherCommand(EventScript script, GameCanvas game) {
        switch (script.opcode) {
            case "InfoWindow":
                return this.showInfoWindow(script, game);
            case "TextWindow":
                this.dialogue.show(script.speakerSide, script.targetId, script.dialogueText);
                return EventScene.STATE_DIALOGUE_OPENING;
            case "BGMask":
                this.backdrop.setMask(script);
                return KEEP_STATE;
            case "PlaySound":
                playSound(script, GameCanvas.commonResources);
                return KEEP_STATE;
            case "PlayRSound":
                playSound(script, this.backdrop.resources());
                return KEEP_STATE;
            case "StopSound":
                AudioPlayer.stop(script.audioChannel);
                return KEEP_STATE;
            case "PlayMovie":
                return EventScene.STATE_PLAY_MOVIE;
            case "reverseBG":
                this.backdrop.toggleFlip();
                return KEEP_STATE;
            case "LoadData":
                return this.backdrop.load(script.dataResourceNames) ? KEEP_STATE : LOAD_FAILED;
            case "Choice":
                this.choiceMenu.restart();
                return EventScene.STATE_CHOICE;
            case "endChoice":
                this.choiceMenu.restart();
                return EventScene.STATE_CHOICE_CLOSING;
            case "EndScript":
                return EventScene.STATE_FINISH;
            default:
                return KEEP_STATE;
        }
    }

    private static void playSound(EventScript script, ResourceArchive resources) {
        if (script.restartSoundOnResume) {
            AudioPlayer.playResumable(script.audioChannel, resources.sound(script.soundResourceName), 100);
        } else {
            AudioPlayer.play(script.audioChannel, resources.sound(script.soundResourceName), 100);
        }
    }

    /**
     * Prepare and open an info window.
     *
     * A memo-update window appears only when memo progress changed. The
     * first kind-10 window instead switches to event 100 after a fade.
     */
    private int showInfoWindow(EventScript script, GameCanvas game) {
        this.infoWindow.kind = script.infoWindowKind;
        this.infoWindow.detail = script.targetId;
        if (this.infoWindow.kind == EventInfoWindow.KIND_MEMO_UPDATED) {
            if (!game.saveData.hasMemoProgressChanged()) {
                return KEEP_STATE;
            }

            game.saveData.setMemoProgressChanged(false);
        }

        this.infoWindow.prepare(game);
        if (this.infoWindow.memoEventPending) {
            game.gameState.setCurrentEventId(EventScene.MEMO_EVENT_ID);
            game.gameState.setGameMode(1);
            game.sceneGraph.startFade(0);
            this.infoWindow.memoEventPending = false;
            return EventScene.STATE_FADE_TO_FINISH;
        }

        game.sceneGraph.setChildDrawOrder(this.infoWindow.panel, 0);
        return EventScene.STATE_INFO_OPENING;
    }
}
