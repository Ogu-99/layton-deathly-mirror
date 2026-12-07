package c;

/** Japanese text for download, connection and exit dialogs. */
public interface DialogText {
    /**
     * Dialog rows of message markup, first choice and second choice.
     *
     * Callers pass one-based dialog numbers to
     * {@link GameCanvas#pollSystemDialog}. Message-only rows have null
     * choices and close with the Select key.
     */
    String[][] SYSTEM_DIALOGS = new String[][]{
        // Rough English: Download DENA. You need a microSD card with about 2 MB
        // or more free space. This is a large download. A flat-rate mobile data
        // plan is strongly recommended. Download now? Choices: Yes / No. The
        // source does not explain what DENA stands for.
        {
            "◆DENAのダウンロード[br][br]DENAをダウンロードします。[br]"
                + "ご利用には約２Mbyte以上の空きの[br]あるmicroSDカードが必要です。[br]"
                + "また、大容量のデータをダウンロード[br]しますので、パケット定額サービスの[br]加入を強くお勧め致します。[br]"
                + "[br]　　　ダウンロードしますか？[end]",
            "はい",
            "いいえ"
        },
        // Rough English: Error: The battery is low and may run out during the
        // download. Connect the AC adapter or charge the battery before
        // downloading. Choices: Retry / Exit app.
        {
            "◆エラー[br][br]電池残量が少ないです。[br]ダウンロード中に電池が切れる可能性[br]があります。[br]"
                + "ACアダプタをつないだ状態にするか、[br]充電後にダウンロードして下さい。[end]",
            "リトライ",
            "アプリ終了"
        },
        // Rough English: Error: A communication error occurred. Check signal
        // reception and the app settings. Choices: Retry / Exit app.
        {"◆エラー[br][br]通信中にエラーが発生しました。[br]電波状況や、アプリの設定をご確認[br]下さい。[end]", "リトライ", "アプリ終了"},
        // Rough English: Error: An error occurred while reading the microSD
        // card. Press Confirm to exit the app and check the card.
        {"◆エラー[br][br]microSD読み込み中にエラーが発生[br]しました。[br]決定キーでアプリを終了し、microSD[br]を確認して下さい。[end]", null, null},
        // Rough English: Error: An error occurred while writing to the microSD
        // card. Press Confirm to exit the app and check the card.
        {"◆エラー[br][br]microSD書き込み中にエラーが発生[br]しました。[br]決定キーでアプリを終了し、microSD[br]を確認して下さい。[end]", null, null},
        // Rough English: Error: No microSD card is inserted. Press Confirm to
        // exit the app and check the card. If a card is already inserted then
        // its data may be damaged.
        {
            "◆エラー[br][br]microSDが挿入されていません。[br]決定キーでアプリを終了し、[br]"
                + "microSDを確認して下さい。[br][br]※microSDが挿入されているにも[br]"
                + "　かかわらずこのエラーが出る場合、[br]　microSD内のデータが壊れている[br]　可能性があります。[br]"
                + "　microSDを確認して下さい。[end]",
                null,
                null
        },
        // Rough English: Error: The microSD card does not have enough free
        // space. Free about 2 MB or more before downloading.
        {"◆エラー[br][br]microSDの空き容量が足りません。[br]約２Mbyte以上の空き容量がある[br]状態で、ダウンロードして下さい。[end]", null, null},
        // Rough English: Download again: An error occurred on the previous
        // launch. The download may be incomplete or the data may be damaged.
        // Download again? Choices: Yes / No.
        {
            "◆再ダウンロード[br][br]前回起動時にエラーが発生しました。[br]データがダウンロード途中か、データ[br]"
                + "が壊れている可能性があります。[br][br][br]　　　再ダウンロードしますか？[end]",
            "はい",
            "いいえ"
        },
        // Rough English: Check result: Set the app setting "Icon information"
        // to "Use". Press Confirm to exit the app. The exact setting label may
        // depend on the phone.
        {"◆確認結果[br][br]ソフト設定項目のアイコン情報設定を[br]「利用する」にして下さい。[br]決定キーでアプリを終了します。[end]", null, null},
        // Rough English: Non-member error: You cannot play without a
        // membership. Register with "Professor Layton Mobile" and restart the
        // app. Membership also gives access to other content. Connect to
        // "Professor Layton Mobile"? Choices: Yes / No.
        {
            "◆非会員エラー[br][br]非会員の為、本アプリをプレイする事が[br]出来ません。[br]"
                + "「ﾚｲﾄﾝ教授ﾓﾊﾞｲﾙ」で会員登録をした後、[br]もう一度アプリを起動してください。[br]"
                + "会員登録すると、他のさまざまな[br]コンテンツも遊べるようになります。[br][br]"
                + "「ﾚｲﾄﾝ教授ﾓﾊﾞｲﾙ」に接続しますか？[end]",
            "はい",
            "いいえ"
        },
        // Rough English: Continuing requires mobile points. Spend Mobile
        // Picarats to buy the next chapter? The panel then shows the current
        // Mobile Picarat balance. Choices: Yes / No. The Japanese uses both
        // "mobile points" and "Mobile Picarats" here.
        {
            "引き続きプレイするには[br]モバイルポイントが必要です。[br]モバイルピカラットを消費して、[br]"
                + "次の章を購入しますか？[br][br][br]　　　　【現在のモバイルピカラット】[br]"
                + "　　　　　　　　　　＞ポイント[end]",
            "はい",
            "いいえ"
        },
        // Rough English: Continuing requires mobile points. Connect to the
        // website to buy more Mobile Picarats? The panel then shows the current
        // Mobile Picarat balance. Choices: Yes / No.
        {
            "引き続きプレイするには[br]モバイルポイントが必要です。[br]サイトへ接続して、モバイルピカラット[br]"
                + "を追加購入しますか？[br][br][br]　　　　【現在のモバイルピカラット】[br]"
                + "　　　　　　　　　　＞ポイント[end]",
            "はい",
            "いいえ"
        },
        // Rough English: The server is under maintenance. Sorry for the
        // inconvenience. Wait a while before starting the app again. Press
        // Confirm to exit the app.
        {
            "◆サーバーメンテナンス中[br][br]現在サーバーメンテナンス中です。[br]ご迷惑をおかけいたしますが、[br]"
                + "しばらく経ってから[br]アプリを起動していただくよう、[br]お願い致します。[br][br]"
                + "決定キーでアプリを終了します。[end]",
            null,
            null
        },
        // Rough English: Website connection: Connecting closes the app and
        // loses unsaved progress. Save before connecting? Choices: Yes / No.
        {
            "　[br][br]◆サイト接続確認[br][br]サイトに接続すると、アプリが終了し、[br]"
                + "記録していない進行情報が[br]失われてしまいます。[br][br]セーブしてから接続しますか？[end]",
            "はい",
            "いいえ"
        },
        // Rough English: Exit confirmation: Exiting now loses unsaved progress.
        // Save before exiting? Choices: Yes / No.
        {"　[br][br]◆終了確認[br][br]このままアプリを終了すると、[br]記録していない進行情報が[br]失われてしまいます。[br][br]セーブしてから終了しますか？[end]", "はい", "いいえ"}
    };
}
