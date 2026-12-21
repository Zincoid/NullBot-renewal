package com.zincoid.nullbot.bot.spi.model;

import com.zincoid.nullbot.bot.spi.SpiException;

/**
 * 消息段模型。
 * <p>Message segment model.</p>
 */
public sealed interface MsgSegment permits
        MsgSegment.Text,
        MsgSegment.Media,
        MsgSegment.At,
        MsgSegment.Reply,
        MsgSegment.Face,
        MsgSegment.Raw {

    /**
     * 文本段。
     * <p>Text segment.</p>
     *
     * @param text the text content
     */
    record Text(String text) implements MsgSegment {

        public Text {
            if (text == null) throw SpiException.invalid("Missing text");
        }
    }

    /**
     * 媒体段：图片、视频或语音。
     * <p>Media segment: image, video, or voice.</p>
     */
    sealed interface Media extends MsgSegment permits Image, Video, Voice {

        /**
         * 媒体地址。
         * <p>The media url.</p>
         *
         * @return the media url
         */
        String url();

        /**
         * 原始文件名，可能为 null。
         * <p>The original filename, possibly null.</p>
         *
         * @return the original filename, or null
         */
        String file();
    }

    /**
     * 图片段。
     * <p>Image segment.</p>
     *
     * @param url  the image url
     * @param file original filename, nullable
     */
    record Image(String url, String file) implements Media {

        public Image {
            if (url == null) throw SpiException.invalid("Missing url");
        }

        public Image(String url) {
            this(url, null);
        }
    }

    /**
     * 视频段。
     * <p>Video segment.</p>
     *
     * @param url  the video url
     * @param file original filename, nullable
     */
    record Video(String url, String file) implements Media {

        public Video {
            if (url == null) throw SpiException.invalid("Missing url");
        }

        public Video(String url) {
            this(url, null);
        }
    }

    /**
     * 语音段。
     * <p>Voice segment.</p>
     *
     * @param url  the voice url
     * @param file original filename, nullable
     */
    record Voice(String url, String file) implements Media {

        public Voice {
            if (url == null) throw SpiException.invalid("Missing url");
        }

        public Voice(String url) {
            this(url, null);
        }
    }

    /**
     * 提及段。
     * <p>Mention segment.</p>
     *
     * @param userId mentioned user's id
     */
    record At(String userId) implements MsgSegment {

        public At {
            if (userId == null) throw SpiException.invalid("Missing userId");
        }
    }

    /**
     * 回复段。
     * <p>Reply segment.</p>
     *
     * @param messageId the quoted message id
     */
    record Reply(String messageId) implements MsgSegment {

        public Reply {
            if (messageId == null) throw SpiException.invalid("Missing messageId");
        }
    }

    /**
     * 表情段。
     * <p>Face segment.</p>
     *
     * @param id the face id
     */
    record Face(String id) implements MsgSegment {

        public Face {
            if (id == null) throw SpiException.invalid("Missing id");
        }
    }

    /**
     * 未建模段回退。
     * <p>Unmodeled segment fallback.</p>
     *
     * @param type the original type
     * @param data the raw data, nullable
     */
    record Raw(String type, String data) implements MsgSegment {

        public Raw {
            if (type == null) throw SpiException.invalid("Missing type");
        }
    }
}
