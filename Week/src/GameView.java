import java.awt.*;
import java.util.List;
import javax.swing.*;

/** 화면 입력은 Actions를 통해 ClientMain으로 전달한다. 소켓과 게임 규칙은 화면에서 다루지 않는다. */
public final class GameView extends JPanel implements Scrollable {
    private static final long serialVersionUID = 1L;

    public interface Actions {
        void connect(String host, int port, String nickname);
        void disconnect();
        void sendChat(String text);
        void startGame();
        void resetGame();
        void play(String action, int amount);
    }

    private final JTextField hostField = TableStyle.input("127.0.0.1", 128);
    private final JTextField portField = TableStyle.input("5555", 66);
    private final JTextField nicknameField = TableStyle.input("", 133);
    private final JTextField amountField = TableStyle.input("20", 88);
    private final JTextField chatField = TableStyle.input("", 110);
    private final JButton connectButton = TableStyle.button("접속", TableStyle.MINT, 76);
    private final JButton disconnectButton = TableStyle.button("나가기", TableStyle.LINE, 77);
    private final JButton startButton = TableStyle.button("게임 시작", TableStyle.MINT, 162);
    private final JButton resetButton = TableStyle.button("칩 초기화", TableStyle.LINE, 116);
    private final JButton sendButton = TableStyle.button("전송", TableStyle.MINT, 58);
    private final JButton checkButton = TableStyle.button("체크", TableStyle.LINE, 100);
    private final JButton callButton = TableStyle.button("콜", TableStyle.MINT, 118);
    private final JButton foldButton = TableStyle.button("폴드", TableStyle.LINE, 100);
    private final JButton allInButton = TableStyle.button("올인", TableStyle.RED, 100);
    private final JButton betButton = TableStyle.button("베트", TableStyle.GOLD, 115);
    private final JButton minButton = TableStyle.button("최소", TableStyle.LINE, 54);
    private final JButton halfButton = TableStyle.button("하프 팟", TableStyle.LINE, 60);
    private final JButton potButton = TableStyle.button("팟", TableStyle.LINE, 54);
    private final JLabel title = TableStyle.label("텍사스 홀덤", 22, TableStyle.TEXT);
    private final JLabel online = TableStyle.label("", 14, TableStyle.MINT);
    private final JLabel phaseLabel = TableStyle.label("게임 대기", 17, TableStyle.TEXT);
    private final JLabel potLabel = TableStyle.label("", 13, TableStyle.MUTED);
    private final JLabel turnLabel = TableStyle.label("", 15, TableStyle.MINT);
    private final JLabel statusLabel = TableStyle.label("", 14, TableStyle.MUTED);
    private final JLabel betHelpLabel = TableStyle.label("", 13, TableStyle.MUTED);
    private final JLabel playersLabel = TableStyle.label("", 14, TableStyle.TEXT);
    private final JLabel hostLabel = TableStyle.label("", 12, TableStyle.GOLD);
    private final JPanel playerRows = TableStyle.row(new GridLayout(0, 1, 0, 2));
    private final JTextArea chatArea = new JTextArea();
    private final JTextArea resultArea = new JTextArea();
    private final JTabbedPane infoTabs = new JTabbedPane();
    private final JPanel login = TableStyle.row(new FlowLayout(FlowLayout.RIGHT, 7, 0));
    private final JPanel commands = TableStyle.panel(new CardLayout());
    private final CardView[] boardLabels = new CardView[5];
    private final CardView[] handLabels = {new CardView(true), new CardView(true)};
    private final PokerTable table;
    private transient GameState state;
    private long displayedResult;
    private boolean connected;
    private int myId;

    public GameView(Actions actions) {
        setLayout(new BorderLayout());
        setBackground(TableStyle.BACK);
        setPreferredSize(new Dimension(920, 780));
        for (int i = 0; i<5; i++) boardLabels[i] = new CardView(false);
        table = new PokerTable(boardLabels, handLabels);
        add(createHeader(), BorderLayout.NORTH);

        JPanel body = TableStyle.row(new BorderLayout(12, 0));
        body.setBorder(BorderFactory.createEmptyBorder(10, 16, 14, 16));
        JPanel play = TableStyle.row(new BorderLayout(0, 6));
        JPanel stage = TableStyle.row(new BorderLayout());
        stage.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        stage.add(phaseLabel, BorderLayout.WEST);
        potLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        stage.add(potLabel, BorderLayout.CENTER);
        play.add(stage, BorderLayout.NORTH);
        play.add(table, BorderLayout.CENTER);
        play.add(createCommands(), BorderLayout.SOUTH);
        body.add(play, BorderLayout.CENTER);
        body.add(createSidebar(), BorderLayout.EAST);
        add(body, BorderLayout.CENTER);
        listen(actions);
        setDisconnected("서버 주소와 닉네임을 입력해 주세요.");
    }

    // 작은 창에서는 먼저 패와 테이블을 함께 축소하고, 조작이 어려워지면 스크롤한다.
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    public boolean getScrollableTracksViewportWidth() { return getParent() != null && getParent().getWidth() >= 785; }
    public boolean getScrollableTracksViewportHeight() { return getParent() != null && getParent().getHeight() >= 665; }
    public int getScrollableUnitIncrement(Rectangle r, int axis, int direction) { return 24; }
    public int getScrollableBlockIncrement(Rectangle r, int axis, int direction) { return 125; }

    private JPanel createHeader() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(TableStyle.PANEL);
        bar.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 16));
        title.setIcon(TableStyle.logo());
        bar.add(title, BorderLayout.WEST);
        login.add(TableStyle.label("서버", 13, TableStyle.MUTED)); login.add(hostField);
        login.add(TableStyle.label("포트", 13, TableStyle.MUTED)); login.add(portField);
        login.add(TableStyle.label("닉네임", 13, TableStyle.MUTED)); login.add(nicknameField);
        login.add(connectButton);
        JPanel details = TableStyle.row(new BorderLayout(15, 0));
        online.setHorizontalAlignment(SwingConstants.RIGHT);
        details.add(online, BorderLayout.CENTER);
        details.add(login, BorderLayout.EAST);
        bar.add(details, BorderLayout.CENTER);
        bar.add(disconnectButton, BorderLayout.EAST);
        return bar;
    }

    private JPanel createCommands() {
        // 게임 중에는 베팅 버튼, 판이 끝나면 다음 판 시작 버튼을 같은 위치에 놓는다.
        commands.setPreferredSize(new Dimension(500, 140));
        commands.setBorder(BorderFactory.createEmptyBorder(10, 14, 13, 14));
        JPanel playing = TableStyle.row(new BorderLayout(0, 8));
        JPanel line = TableStyle.row(new BorderLayout(7, 0));
        line.add(turnLabel, BorderLayout.WEST);
        betHelpLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        line.add(betHelpLabel, BorderLayout.CENTER);
        playing.add(line, BorderLayout.NORTH);

        JPanel moves = TableStyle.row(new GridLayout(1, 4, 8, 0));
        moves.add(foldButton);
        moves.add(checkButton);
        moves.add(callButton);
        moves.add(allInButton);
        playing.add(moves, BorderLayout.CENTER);
        JPanel raises = TableStyle.row(new BorderLayout(7, 0));
        JPanel money = TableStyle.row(new BorderLayout(8, 0));
        money.add(TableStyle.label("이번 총액", 13, TableStyle.MUTED), BorderLayout.WEST);
        amountField.setHorizontalAlignment(JTextField.RIGHT);
        money.add(amountField, BorderLayout.CENTER);
        raises.add(money, BorderLayout.CENTER);
        JPanel sizes = TableStyle.row(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        sizes.add(minButton);
        sizes.add(halfButton);
        sizes.add(potButton);
        sizes.add(betButton);
        raises.add(sizes, BorderLayout.EAST);
        halfButton.setToolTipText("콜한 뒤의 판돈을 기준으로 절반만큼 올릴 총액을 입력합니다.");
        potButton.setToolTipText("콜한 뒤의 판돈만큼 올릴 총액을 입력합니다.");
        playing.add(raises, BorderLayout.SOUTH);

        JPanel lobby = TableStyle.row(new GridLayout(2, 1));
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        lobby.add(statusLabel);
        JPanel next = TableStyle.row(new FlowLayout(FlowLayout.CENTER, 10, 7));
        next.add(startButton);
        next.add(resetButton);
        lobby.add(next);
        commands.add(lobby,"대기"); commands.add(playing,"진행");
        return commands;
    }

    private JPanel createSidebar() {
        JPanel side = TableStyle.row(new BorderLayout(0, 10));
        side.setPreferredSize(new Dimension(252, 400));
        JPanel players = TableStyle.panel(new BorderLayout(0, 9));
        players.setBorder(BorderFactory.createEmptyBorder(11, 9, 10, 9));
        JPanel head = TableStyle.row(new BorderLayout(2, 0));
        playersLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 7));
        head.add(playersLabel, BorderLayout.WEST);
        hostLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        head.add(hostLabel, BorderLayout.CENTER);
        players.add(head, BorderLayout.NORTH);
        players.add(playerRows, BorderLayout.CENTER);
        side.add(players, BorderLayout.NORTH);

        JPanel chat = TableStyle.panel(new BorderLayout(0, 6));
        chat.setBorder(BorderFactory.createEmptyBorder(0, 4, 9, 4));
        infoTabs.addTab("채팅 · 안내", TableStyle.history(chatArea));
        infoTabs.addTab("판 결과", TableStyle.history(resultArea));
        TableStyle.tabs(infoTabs);
        chat.add(infoTabs, BorderLayout.CENTER);
        JPanel input = TableStyle.row(new BorderLayout(6, 0));
        input.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        input.add(chatField, BorderLayout.CENTER);
        input.add(sendButton, BorderLayout.EAST);
        chat.add(input, BorderLayout.SOUTH);
        side.add(chat, BorderLayout.CENTER);
        return side;
    }

    private JPanel playerRow(String name, String chips, String bet, String total, boolean active, boolean header) {
        JPanel panel = TableStyle.row(new BorderLayout(0, 0));
        panel.setPreferredSize(new Dimension(232, header?25:29));
        panel.setBorder(BorderFactory.createEmptyBorder(1, 5, 1, 5));
        if (active) { panel.setOpaque(true); panel.setBackground(new Color(0x1d403e)); }
        Color color = active?TableStyle.MINT:header?TableStyle.MUTED:TableStyle.TEXT;
        int size = header?12:13;
        JLabel nickname = TableStyle.label(name, size, color);
        nickname.setToolTipText(name);
        panel.add(nickname, BorderLayout.CENTER);
        JPanel numbers = TableStyle.row(new GridLayout(1, 3, 2, 0));
        numbers.setPreferredSize(new Dimension(144, 24));
        for (String value:new String[]{chips, bet, total}) {
            JLabel number = TableStyle.label(value, size, color);
            number.setHorizontalAlignment(SwingConstants.RIGHT);
            numbers.add(number);
        }
        panel.add(numbers, BorderLayout.EAST);
        return panel;
    }

    private void updatePlayers() {
        playerRows.removeAll();
        playerRows.add(playerRow("닉네임","보유 칩","베팅","누적", false, true));
        hostLabel.setText("");
        int count = 0;
        if (state != null) for (GameState.Seat p:state.seats) {
            if (!p.status().equals("LEFT")) count++;
            if (p.id() == state.hostId) hostLabel.setText("방장  "+p.nickname());
            String who = p.nickname()+(p.id() == myId?" · 나":"");
            playerRows.add(playerRow(who, PokerTable.number(p.chips()), String.valueOf(p.bet()),
                    String.valueOf(p.contribution()), p.id() == state.turnId, false));
        }
        playersLabel.setText("참가자   "+count+" / 6");
        if (count == 0) playerRows.add(TableStyle.label("접속한 참가자가 없습니다.", 12, TableStyle.MUTED));
        playerRows.revalidate();
        playerRows.repaint();
    }

    // 접속과 게임 입력은 ClientMain으로 전달하고, 채팅과 금액 입력은 엔터로도 처리한다.
    private void listen(Actions actions) {
        nicknameField.addActionListener(e -> connectButton.doClick());
        amountField.addActionListener(e -> betButton.doClick());
        minButton.addActionListener(e -> preset(0));
        halfButton.addActionListener(e -> preset(0.5));
        potButton.addActionListener(e -> preset(1));
        connectButton.addActionListener(event -> {
            try {
                int port = Integer.parseInt(portField.getText().trim());
                String host = hostField.getText().trim();
                String nickname = nicknameField.getText().trim();
                if (host.isEmpty() || port < 1 || port > 65535 || nickname.isEmpty()) {
                    showError("서버 주소, 포트, 닉네임을 확인하세요.");
                    return;
                }
                actions.connect(host, port, nickname);
            } catch (NumberFormatException e) {
                showError("포트는 숫자로 입력하세요.");
            }
        });
        disconnectButton.addActionListener(event -> actions.disconnect());
        startButton.addActionListener(event -> actions.startGame());
        resetButton.addActionListener(event -> actions.resetGame());
        allInButton.addActionListener(event -> actions.play("ALLIN", 0));
        checkButton.addActionListener(event -> actions.play("CHECK", 0));
        callButton.addActionListener(event -> actions.play("CALL", 0));
        foldButton.addActionListener(event -> actions.play("FOLD", 0));
        betButton.addActionListener(event -> {
            try {
                int amount = Integer.parseInt(amountField.getText().trim());
                if (amount <= 0 || state == null) { showError("양의 정수 금액을 입력하세요."); return; }
                actions.play(state.currentBet == 0 ? "BET" : "RAISE", amount);
            } catch (NumberFormatException e) { showError("베팅 총액은 정수로 입력하세요."); }
        });
        sendButton.addActionListener(event -> submitChat(actions));
        chatField.addActionListener(event -> submitChat(actions));
    }

    // 금액 버튼은 입력만 돕는다. 베트 또는 레이즈를 눌러야 서버가 요청을 검사한다.
    private void preset(double ratio) {
        if (!betButton.isEnabled() || state == null) return;
        GameState.Seat me = state.find(myId);
        // 먼저 콜 금액을 판돈에 더해 팟 크기를 구한 다음 최소 레이즈와 남은 칩을 반영한다.
        int call = state.currentBet-me.bet();
        int min = state.currentBet == 0 ? 20 : state.minRaise;
        int raise = Math.max(min, (int)((state.pot+call)*ratio));
        int target = Math.min(me.bet()+me.chips(), state.currentBet+raise);
        amountField.setText(String.valueOf(target));
    }

    private void submitChat(Actions actions) {
        String text = chatField.getText().trim();
        if (!connected || text.isEmpty()) { return; }
        if (text.length() > 200) { showError("채팅은 200자까지 입력할 수 있습니다."); return; }
        actions.sendChat(text);
        infoTabs.setSelectedIndex(0);
        chatField.setText("");
    }

    public void setConnecting() {
        setFieldsEnabled(false);
        login.setVisible(false);
        disconnectButton.setVisible(true);
        disconnectButton.setEnabled(true);
        online.setText("서버 연결 중    ");
        statusLabel.setText("서버에 연결하고 있습니다.");
        statusLabel.setForeground(TableStyle.MUTED);
    }

    public String myNickname() {
        GameState.Seat me = state == null ? null : state.find(myId);
        return me == null ? "" : me.nickname();
    }

    public void setConnected(int id) {
        myId = id;
        connected = true;
        chatArea.setText(""); chatField.setText("");
        sendButton.setEnabled(true);
        chatField.setEnabled(true);
        statusLabel.setText("서버에 접속했습니다.");
    }
    private void setFieldsEnabled(boolean enabled) {
        hostField.setEnabled(enabled);
        portField.setEnabled(enabled);
        nicknameField.setEnabled(enabled);
        connectButton.setEnabled(enabled);
    }

    public void setDisconnected(String message) {
        connected = false;
        myId = 0;
        state = null;
        setActionPending();
        setFieldsEnabled(true);
        disconnectButton.setVisible(false);
        disconnectButton.setEnabled(false);
        login.setVisible(true);
        sendButton.setEnabled(false);
        chatField.setEnabled(false);
        online.setText(""); phaseLabel.setText("게임 대기");
        potLabel.setText("블라인드   10 / 20   ");
        statusLabel.setText(message);
        statusLabel.setForeground(TableStyle.MUTED);
        startButton.setText("게임 시작");
        resetButton.setVisible(false);
        ((CardLayout)commands.getLayout()).show(commands,"대기");
        table.update(null, 0);
        updatePlayers();
        setHand(List.of());
        setResult(HandResult.empty());
    }

    /** 서버에서 /STATE를 받을 때마다 좌석과 행동 가능 여부를 함께 갱신한다. */
    public void setTable(GameState snapshot) {
        state = snapshot;
        updatePlayers();
        table.update(state, myId);
        online.setText("●   서버 연결됨     /     "+myNickname()+"    ");
        phaseLabel.setText(GameState.phaseText(state.phase)+"  ");
        potLabel.setText("현재 베팅   "+PokerTable.number(state.currentBet)+"       블라인드   10 / 20   ");
        GameState.Seat actor = state.find(state.turnId);
        turnLabel.setText(actor == null ? "" : actor.id() == myId ? "내 차례" : actor.nickname()+" 차례");
        turnLabel.setForeground(actor != null && actor.id() == myId ? TableStyle.MINT : TableStyle.TEXT);
        ((CardLayout)commands.getLayout()).show(commands, state.running()?"진행":"대기");
        long eligible = state.seats.stream().filter(p -> !p.status().equals("LEFT") && p.chips() > 0).count();
        long present = state.seats.stream().filter(p -> !p.status().equals("LEFT")).count();
        boolean host = connected && myId == state.hostId;
        startButton.setText(state.phase.equals("WAITING") ? "게임 시작" : "다음 판 시작");
        startButton.setEnabled(host && eligible >= 2 && !state.running());
        resetButton.setEnabled(host && present >= 2 && eligible<2 && !state.running());
        resetButton.setVisible(present >= 2 && eligible<2);
        statusLabel.setForeground(TableStyle.MUTED);
        statusLabel.setText(present<2 ? "두 명 이상 접속하면 게임을 시작할 수 있습니다." :
                eligible<2 ? "방장이 칩을 초기화하면 새 게임을 시작할 수 있습니다." :
                host ? "방장입니다. 준비되면 시작 버튼을 눌러 주세요." : "방장이 시작할 때까지 기다려 주세요.");
        GameState.Seat me = state.find(myId);
        boolean myTurn = connected && state.running() && state.turnId == myId && me != null;
        // 콜은 현재 베팅과 이미 낸 금액의 차이만큼이며, 보유액을 넘으면 남은 칩만 낸다.
        int toCall = me == null ? 0 : state.currentBet - me.bet();
        int minimum = state.currentBet == 0 ? 20 : state.currentBet + state.minRaise;
        checkButton.setEnabled(myTurn && toCall == 0);
        int payment = me == null ? 0 : Math.min(Math.max(0, toCall), me.chips());
        callButton.setText(payment == 0 ? "콜" : "콜 " + payment + (myTurn && payment == me.chips() ? " · 올인" : ""));
        callButton.setEnabled(myTurn && toCall > 0);
        allInButton.setEnabled(myTurn && (me.bet() + me.chips() <= state.currentBet || me.canRaise()));
        foldButton.setEnabled(myTurn);
        betButton.setText(state.currentBet == 0 ? "베트" : "레이즈");
        betButton.setEnabled(myTurn && me.canRaise() && me.bet() + me.chips() > state.currentBet);
        amountField.setEnabled(betButton.isEnabled());
        amountField.setText(String.valueOf(me == null ? minimum : Math.min(minimum, me.bet() + me.chips())));
        String help = "베팅 총액은 이번 단계에서 낼 누적 금액입니다.";
        if (myTurn) {
            if (toCall >= me.chips()) { help = "남은 칩 " + me.chips() + "개로 올인 콜하거나 폴드할 수 있습니다."; }
            else if (!me.canRaise()) { help = "이번 차례에는 추가 레이즈를 할 수 없습니다."; }
            else { help = "최소 총액 " + minimum + " · 부족하면 올인 가능"; }
        }
        betHelpLabel.setText(help);
        for (JButton b : new JButton[]{minButton, halfButton, potButton}) b.setEnabled(betButton.isEnabled());
    }
    // 같은 버튼을 연속으로 눌러 중복 요청을 보내지 않도록 응답을 기다린다.
    public void setActionPending() {
        for (JButton button : new JButton[] {startButton, resetButton, checkButton, callButton, foldButton, betButton, allInButton, minButton, halfButton, potButton}) {
            button.setEnabled(false);
        }
        amountField.setEnabled(false);
    }

    /** 서버가 보낸 정산값을 표시한다. 이 함수에서는 칩을 더하지 않는다. */
    public void setResult(HandResult result) {
        table.showResult(result);
        if (result.handNumber() > 0 && state != null && !state.running()) {
            StringBuilder winners = new StringBuilder();
            for (HandResult.Entry e : result.entries()) {
                if (e.award() == 0) continue;
                if (winners.length() > 0) winners.append("     /     ");
                winners.append(e.nickname()).append("  ").append(HandEvaluator.categoryName(e.category()))
                        .append("  ·  ").append(PokerTable.number(e.award())).append("개 수령");
            }
            if (winners.length() > 0 && !resetButton.isEnabled() && state.seats.size() >= 2) {
                String summary = winners.toString();
                if (statusLabel.getFontMetrics(statusLabel.getFont()).stringWidth(summary) > 450) {
                    summary = "판돈 "+PokerTable.number(result.totalPot())+"개 정산 완료  ·  판 결과에서 지급액을 확인하세요.";
                }
                statusLabel.setText(summary);
                statusLabel.setForeground(TableStyle.GOLD);
            }
        }
        if (result.type().equals("NONE")) {
            resultArea.setText("판이 끝나면 승자와 정산 결과를 표시합니다.");
            if (displayedResult != 0) { infoTabs.setSelectedIndex(0); }
            displayedResult = 0;
            return;
        }
        StringBuilder text = new StringBuilder("제 " + result.handNumber() + "판 정산\n");
        text.append("전체 판돈: ").append(result.totalPot()).append("개\n");
        text.append("팟별 지급 내역\n");
        for (int i = 0; i < result.pots().size(); i++) {
            HandResult.Pot pot = result.pots().get(i);
            text.append(i == 0 ? "메인팟" : "사이드팟 " + i).append(": ").append(pot.amount()).append("개\n");
            for (var payout : pot.payouts().entrySet()) {
                String nickname = result.entries().stream().filter(e -> e.id() == payout.getKey())
                        .findFirst().orElseThrow().nickname();
                text.append("  ").append(nickname).append(" → ").append(payout.getValue()).append("개\n");
            }
            if (pot.payouts().size() > 1) { text.append("  동점 분배\n"); }
        }
        text.append("\n참가자별 결과\n");
        for (HandResult.Entry entry : result.entries()) {
            text.append(entry.nickname()).append(entry.award() > 0 ? " · 팟 수령" : "").append('\n');
            text.append(HandEvaluator.categoryName(entry.category())).append(" / 수령 ")
                    .append(entry.award()).append("개\n");
            if (entry.refund() > 0) { text.append("초과 베팅 반환: ").append(entry.refund()).append("개\n"); }
            if (!entry.hand().isEmpty()) {
                text.append("개인 카드: ").append(cardText(entry.hand())).append('\n');
                text.append("최상위 5장: ").append(cardText(entry.bestFive())).append('\n');
            } else { text.append("폴드 승리이므로 카드를 공개하지 않습니다.\n"); }
            text.append('\n');
        }
        resultArea.setText(text.toString());
        resultArea.setCaretPosition(0);
        if (displayedResult != result.handNumber()) { infoTabs.setSelectedIndex(1); }
        displayedResult = result.handNumber();
    }

    private static String cardText(List<Card> cards) {
        return cards.stream().map(Card::toString).collect(java.util.stream.Collectors.joining(", "));
    }

    public void setHand(List<Card> hand) {
        for (int i = 0; i<handLabels.length; i++) handLabels[i].showCard(i<hand.size()?hand.get(i):null);
    }

    public void appendChat(String text) {
        chatArea.append(text.replaceFirst("^\\[알림\\] ", "· ")+"\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    public void showError(String text) {
        statusLabel.setForeground(TableStyle.RED);
        statusLabel.setText(text);
        infoTabs.setSelectedIndex(0);
        appendChat("[안내] "+text);
    }
}
