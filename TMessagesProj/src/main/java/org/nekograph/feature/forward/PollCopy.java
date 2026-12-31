package org.nekograph.feature.forward;

import android.text.TextUtils;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Arrays;

/** Polls and to-do lists that the server does not forward: the same questions once more, without votes and marks. */
final class PollCopy {

    /** An answer goes by a digit, as in the polls that are made in this app. */
    private static final int FIRST_OPTION = '0', HAS_SOLUTION = 16;

    private PollCopy() {
    }

    /** Only where the app lets make a new one. Pictures of a poll belong to its chat. */
    static boolean can(int account, TLRPC.MessageMedia media, long chat) {
        if (DialogObject.isEncryptedDialog(chat)) return false;
        if (media instanceof TLRPC.TL_messageMediaToDo) return UserConfig.getInstance(account).isPremium() && !ChatObject.isChannelAndNotMegaGroup(-chat, account);
        if (!(media instanceof TLRPC.TL_messageMediaPoll) || hasPictures((TLRPC.TL_messageMediaPoll) media)) return false;
        final TLGen_User user = MessagesController.getInstance(account).getUser(chat);
        return chat < 0 || UserObject.isUserSelf(user) || UserObject.isBot(user);
    }

    private static boolean hasPictures(TLRPC.TL_messageMediaPoll media) {
        if (media.attached_media != null || media.results != null && media.results.solution_media != null) return true;
        for (TLRPC.PollAnswer answer : media.poll.answers) if (answer.media != null) return true;
        return false;
    }

    static TLRPC.TL_messageMediaPoll poll(TLRPC.TL_messageMediaPoll from, boolean channel) {
        final TLRPC.TL_messageMediaPoll media = new TLRPC.TL_messageMediaPoll();
        final TLGen_Poll old = from.poll, poll = media.poll = new TLGen_Poll_poll();
        media.results = new TLGen_PollResults_pollResults();
        poll.creator = true;
        poll.question = old.question;
        // a quiz needs its right answers, and the server tells them only after the vote
        poll.quiz = old.quiz && !right(from).isEmpty();
        poll.multiple_choice = old.multiple_choice;
        poll.public_voters = old.public_voters && !channel;
        poll.open_answers = old.open_answers && poll.public_voters && !poll.quiz;
        poll.revoting_disabled = old.revoting_disabled;
        poll.shuffle_answers = old.shuffle_answers;
        for (TLRPC.PollAnswer answer : old.answers) {
            final TLRPC.TL_pollAnswer same = new TLRPC.TL_pollAnswer();
            same.text = answer.text;
            same.option = new byte[]{(byte) (FIRST_OPTION + poll.answers.size())};
            poll.answers.add(same);
        }
        if (poll.quiz && !TextUtils.isEmpty(from.results.solution)) {
            media.results.solution = from.results.solution;
            media.results.solution_entities = from.results.solution_entities;
            media.results.flags |= HAS_SOLUTION;
        }
        return media;
    }

    /** The places of the right answers, as far as this account knows them. */
    static ArrayList<Integer> right(TLRPC.TL_messageMediaPoll media) {
        final ArrayList<Integer> right = new ArrayList<>();
        if (!media.poll.quiz || media.results == null) return right;
        for (int i = 0; i < media.poll.answers.size(); i++) {
            for (TLGen_PollAnswerVoters votes : media.results.results) if (votes.correct && Arrays.equals(votes.option, media.poll.answers.get(i).option)) right.add(i);
        }
        return right;
    }

    static TLRPC.TL_messageMediaToDo list(TLRPC.TL_messageMediaToDo from) {
        final TLRPC.TL_messageMediaToDo media = new TLRPC.TL_messageMediaToDo();
        media.todo = new TLGen_TodoList();
        media.todo.title = from.todo.title;
        media.todo.list.addAll(from.todo.list);
        media.todo.others_can_append = from.todo.others_can_append;
        media.todo.others_can_complete = from.todo.others_can_complete;
        return media;
    }
}
