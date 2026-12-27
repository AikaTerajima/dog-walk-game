import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class DogWalkGame extends JPanel implements ActionListener, KeyListener {

    // 画面サイズ
    private static final int WIDTH = 800;
    private static final int HEIGHT = 400;
    private static final int GROUND_Y = 300;

    // プレイヤー（犬）のパラメータ
    private int dogX = 120;
    private int dogY = GROUND_Y - 40;
    private int dogWidth = 52;
    private int dogHeight = 42;
    private double dogVelY = 0;
    private boolean isJumping = false;
    private int jumpCount = 0;
    private static final int MAX_JUMPS = 2;
    private int legAnim = 0;
    private int charmAnim = 0;       // 甘え・じゃれつき演出用タイマー
    private int happyAnim = 0;       // 喜び演出用タイマー
    private int barkAnim = 0;        // 吠え演出用タイマー
    private int nextBarkTimer = 180; // 自動で吠えるまでのカウント

    // ゲーム進行管理
    private Timer timer;
    private int score = 0;
    private int nextBossScore = 100; // 最初のボス出現スコア
    private boolean gameOver = false;
    private int spawnTimer = 0;
    private int nextSpawnInterval = 65;
    private Random random = new Random();
    private ArrayList<GameObject> objects = new ArrayList<>();

    // 背景演出（木・鳥・風）
    private ArrayList<BgTree> trees = new ArrayList<>();
    private ArrayList<BgBird> birds = new ArrayList<>();
    private ArrayList<WindStreak> winds = new ArrayList<>();
    private int treeSpawnTimer = 40;
    private int birdSpawnTimer = 140;
    private int windSpawnTimer = 90;

    // ボス犬のパラメータ
    private boolean bossActive = false;
    private int bossX = WIDTH + 50;
    private int bossY = GROUND_Y - 90;
    private int bossWidth = 100;
    private int bossHeight = 90;
    private int bossTargetX = 580; // ボスの定位置
    private int meroGauge = 0;     // メロメロゲージ (0〜100)
    private int bossesDefeated = 0; // 倒したボス数
    private int charmGain = 12;     // 1回の甘えで増えるゲージ量（撃破ごとに減衰）
    private boolean bossDefeatedAnim = false;
    private int bossDefeatTimer = 0;
    private int bossAttackTimer = 0;
    private int nextBossAttackInterval = 50;

    // ハート演出用
    private ArrayList<Heart> hearts = new ArrayList<>();

    // オブジェクト種別
    enum Kind {
        KCAL,      // カリカリ（おやつ・加点）
        STONE,     // 石（障害物）
        BONE,      // 骨（障害物）
        TRASH,     // ゴミ（障害物）
        SQUIRREL   // 小さなリス（障害物・跳ねる）
    }

    static class GameObject {
        int x, y, w, h, speed;
        Kind kind;
        int animTick = 0;

        GameObject(int x, int y, int w, int h, int speed, Kind kind) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.speed = speed;
            this.kind = kind;
        }

        boolean isSnack() {
            return kind == Kind.KCAL;
        }
    }

    static class Heart {
        double x, y, vy;
        int life = 40;

        Heart(double x, double y, double vy) {
            this.x = x;
            this.y = y;
            this.vy = vy;
        }
    }

    static class BgTree {
        double x;
        int scale;
        boolean roundCrown;

        BgTree(double x, int scale, boolean roundCrown) {
            this.x = x;
            this.scale = scale;
            this.roundCrown = roundCrown;
        }
    }

    static class BgBird {
        double x, y, speed;
        int wingTick = 0;

        BgBird(double x, double y, double speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }

    static class WindStreak {
        double x, y, length, speed;
        int alpha = 140;

        WindStreak(double x, double y, double length, double speed) {
            this.x = x;
            this.y = y;
            this.length = length;
            this.speed = speed;
        }
    }

    public DogWalkGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(180, 225, 255));
        setFocusable(true);
        addKeyListener(this);

        // 初期の木をいくつか配置
        trees.add(new BgTree(220, 90, true));
        trees.add(new BgTree(560, 110, false));

        timer = new Timer(16, this); // 約60FPS
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 空のやさしいグラデーション
        GradientPaint sky = new GradientPaint(0, 0, new Color(165, 220, 255), 0, GROUND_Y, new Color(225, 245, 255));
        g2.setPaint(sky);
        g2.fillRect(0, 0, WIDTH, GROUND_Y);

        // 背景の鳥
        drawBirds(g2);

        // 背景の木（地面の奥）
        drawTrees(g2);

        // 風のライン
        drawWinds(g2);

        // 地面
        g2.setColor(new Color(110, 190, 90));
        g2.fillRect(0, GROUND_Y, WIDTH, HEIGHT - GROUND_Y);
        g2.setColor(new Color(90, 165, 72));
        g2.fillRect(0, GROUND_Y, WIDTH, 6);

        // プレイヤー（犬）を描画
        drawDog(g2, dogX, dogY, dogWidth, dogHeight, false);

        // ボス犬を描画
        if (bossActive) {
            drawDog(g2, bossX, bossY, bossWidth, bossHeight, true);
            drawMeroGauge(g2);
        }

        // オブジェクト描画
        for (GameObject obj : objects) {
            drawObject(g2, obj);
        }

        // ハート演出を描画
        g2.setColor(new Color(255, 80, 140));
        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        for (Heart h : hearts) {
            g2.drawString("♥", (int) h.x, (int) h.y);
        }

        // スコア・操作ヒント
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        g2.drawString("SCORE: " + score, 20, 35);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        if (bossActive && !bossDefeatedAnim) {
            g2.setColor(new Color(200, 30, 90));
            g2.drawString("【E / Enter】甘える（+" + charmGain + "%）  【Space×2】2段ジャンプ  【B】吠える", 20, 60);
        } else {
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("【Space×2】2段ジャンプ：石をよけて、カリカリを食べよう  【B】吠える", 20, 60);
        }

        // ゲームオーバー画面
        if (gameOver) {
            g2.setColor(new Color(0, 0, 0, 140));
            g2.fillRect(0, 0, WIDTH, HEIGHT);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 40));
            g2.drawString("GAME OVER", WIDTH / 2 - 125, HEIGHT / 2 - 10);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
            g2.drawString("Spaceキーでリスタート", WIDTH / 2 - 110, HEIGHT / 2 + 30);
        }
    }

    private void drawTrees(Graphics2D g2) {
        for (BgTree t : trees) {
            int tx = (int) t.x;
            int trunkW = Math.max(10, t.scale / 8);
            int trunkH = t.scale / 2;
            int baseY = GROUND_Y + 2;

            // 幹
            g2.setColor(new Color(145, 105, 72, 190));
            g2.fillRoundRect(tx - trunkW / 2, baseY - trunkH, trunkW, trunkH, 4, 4);

            // 葉
            g2.setColor(new Color(95, 175, 105, 190));
            int crownY = baseY - trunkH - t.scale / 3;
            if (t.roundCrown) {
                g2.fillOval(tx - t.scale / 3, crownY, (int) (t.scale * 0.66), (int) (t.scale * 0.55));
                g2.setColor(new Color(125, 200, 125, 170));
                g2.fillOval(tx - t.scale / 4, crownY - 6, t.scale / 3, t.scale / 4);
            } else {
                int[] xs = {tx - t.scale / 3, tx, tx + t.scale / 3};
                int[] ys = {baseY - trunkH + 6, crownY - 14, baseY - trunkH + 6};
                g2.fillPolygon(xs, ys, 3);
            }
        }
    }

    private void drawBirds(Graphics2D g2) {
        g2.setColor(new Color(85, 105, 130, 190));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (BgBird b : birds) {
            int bx = (int) b.x;
            int by = (int) b.y;
            int flap = (int) (Math.sin(b.wingTick * 0.35) * 6);
            g2.drawArc(bx - 10, by - 4 + flap, 10, 10, 0, 150);
            g2.drawArc(bx, by - 4 + flap, 10, 10, 30, 150);
        }
        g2.setStroke(new BasicStroke(1));
    }

    private void drawWinds(Graphics2D g2) {
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (WindStreak w : winds) {
            g2.setColor(new Color(255, 255, 255, Math.max(0, Math.min(255, w.alpha))));
            int x1 = (int) w.x;
            int y1 = (int) w.y;
            int x2 = (int) (w.x + w.length);
            g2.drawLine(x1, y1, x2, y1);
            g2.drawArc(x2 - 8, y1 - 8, 12, 10, 270, 180);
        }
        g2.setStroke(new BasicStroke(1));
    }

    private void drawObject(Graphics2D g2, GameObject obj) {
        int drawY = obj.y;
        if (obj.kind == Kind.SQUIRREL) {
            drawY += (int) (Math.sin(obj.animTick * 0.35) * 6);
        }

        switch (obj.kind) {
            case KCAL -> {
                g2.setColor(new Color(210, 130, 60));
                g2.fillRoundRect(obj.x, drawY, obj.w, obj.h, 8, 8);
                g2.setColor(new Color(255, 220, 160));
                g2.fillOval(obj.x + 4, drawY + 3, 5, 5);
                g2.fillOval(obj.x + 12, drawY + 8, 5, 5);
            }
            case STONE -> {
                g2.setColor(new Color(120, 125, 135));
                g2.fillRoundRect(obj.x, drawY, obj.w, obj.h, 10, 10);
            }
            case BONE -> {
                g2.setColor(new Color(245, 240, 225));
                g2.fillRoundRect(obj.x + 4, drawY + 6, obj.w - 8, obj.h - 12, 6, 6);
                g2.fillOval(obj.x, drawY + 2, 10, 10);
                g2.fillOval(obj.x, drawY + obj.h - 12, 10, 10);
                g2.fillOval(obj.x + obj.w - 10, drawY + 2, 10, 10);
                g2.fillOval(obj.x + obj.w - 10, drawY + obj.h - 12, 10, 10);
            }
            case TRASH -> {
                g2.setColor(new Color(90, 95, 105));
                g2.fillRect(obj.x + 4, drawY + 6, obj.w - 8, obj.h - 6);
                g2.setColor(new Color(70, 75, 85));
                g2.fillRect(obj.x, drawY, obj.w, 6);
            }
            case SQUIRREL -> {
                g2.setColor(new Color(180, 100, 45));
                g2.fillOval(obj.x + obj.w - 10, drawY - 12, 18, 26);
                g2.setColor(new Color(215, 135, 70));
                g2.fillOval(obj.x + obj.w - 6, drawY - 8, 10, 18);

                g2.setColor(new Color(205, 125, 65));
                g2.fillOval(obj.x + 2, drawY + 4, obj.w - 4, obj.h - 4);
                g2.setColor(new Color(255, 235, 200));
                g2.fillOval(obj.x + 6, drawY + 12, 12, 12);

                g2.setColor(new Color(185, 105, 50));
                g2.fillOval(obj.x + 4, drawY - 2, 8, 8);
                g2.fillOval(obj.x + 14, drawY - 2, 8, 8);
                g2.setColor(new Color(255, 185, 185));
                g2.fillOval(obj.x + 6, drawY, 4, 4);
                g2.fillOval(obj.x + 16, drawY, 4, 4);

                g2.setColor(Color.BLACK);
                g2.fillOval(obj.x + 6, drawY + 7, 5, 5);
                g2.setColor(Color.WHITE);
                g2.fillOval(obj.x + 7, drawY + 8, 2, 2);

                g2.setColor(new Color(255, 160, 160, 200));
                g2.fillOval(obj.x + 3, drawY + 12, 5, 3);

                g2.setColor(new Color(90, 50, 30));
                g2.fillOval(obj.x + 1, drawY + 9, 4, 3);
            }
        }
    }

    // 犬の描画（isBoss=trueで大きなボス犬）
    private void drawDog(Graphics2D g2, int x, int y, int w, int h, boolean isBoss) {
        // しっぽ
        double tailSpeed = (!isBoss && (happyAnim > 0 || charmAnim > 0)) ? 0.85 : 0.28;
        int tailWag = (int) (Math.sin(legAnim * tailSpeed) * (isBoss ? 10 : 8));
        g2.setColor(isBoss ? new Color(85, 55, 38) : new Color(195, 132, 74));
        if (isBoss) {
            g2.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + w - 4, y + 32, x + w + 16, y + 14 + tailWag);
        } else {
            g2.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 4, y + 20, x - 13, y + 4 + tailWag);
        }
        g2.setStroke(new BasicStroke(1));

        // 胴体
        int bodyY = y + (isBoss ? 25 : 13);
        int bodyH = h - (isBoss ? 30 : 18);
        g2.setColor(isBoss ? new Color(110, 75, 55) : new Color(224, 164, 102));
        g2.fillRoundRect(x, bodyY, w, bodyH, 18, 18);

        // 首輪＋鈴（プレイヤーのみ）
        if (!isBoss) {
            g2.setColor(new Color(225, 75, 85));
            g2.fillRoundRect(x + w - 20, bodyY + 1, 14, 7, 4, 4);
            g2.setColor(new Color(250, 205, 65));
            g2.fillOval(x + w - 13, bodyY + 6, 7, 7);
        }

        // 頭
        int headSize = isBoss ? 52 : 34;
        int headX = isBoss ? x - 12 : x + w - 24;
        int headY = isBoss ? y : y - 9;
        g2.setColor(isBoss ? new Color(110, 75, 55) : new Color(228, 170, 110));
        g2.fillOval(headX, headY, headSize, headSize);

        // たれ耳
        g2.setColor(isBoss ? new Color(70, 45, 30) : new Color(152, 98, 54));
        g2.fillOval(headX + (isBoss ? 32 : 0), headY - 1, isBoss ? 18 : 13, isBoss ? 26 : 20);

        // マズル（口元のクリーム色）
        if (!isBoss) {
            g2.setColor(new Color(250, 234, 210));
            g2.fillOval(headX + 16, headY + 14, 18, 13);
        }

        // ほっぺた
        if (!isBoss) {
            g2.setColor(new Color(255, 145, 160, 190));
            g2.fillOval(headX + 10, headY + 17, 7, 5);
        }

        // 目
        if (isBoss && bossDefeatedAnim) {
            g2.setColor(new Color(255, 80, 140));
            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2.drawString("♥", headX + 12, headY + 26);
        } else if (!isBoss && (happyAnim > 0 || charmAnim > 0)) {
            g2.setColor(new Color(60, 35, 25));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawArc(headX + 14, headY + 9, 9, 9, 0, 180);
            g2.setStroke(new BasicStroke(1));
        } else {
            g2.setColor(new Color(45, 30, 25));
            int eyeSize = isBoss ? 7 : 6;
            g2.fillOval(headX + (isBoss ? 14 : 16), headY + (isBoss ? 18 : 9), eyeSize, eyeSize);
            g2.setColor(Color.WHITE);
            g2.fillOval(headX + (isBoss ? 15 : 17), headY + (isBoss ? 19 : 10), isBoss ? 3 : 2, isBoss ? 3 : 2);
        }

        // 鼻と口
        g2.setColor(new Color(60, 35, 25));
        if (isBoss) {
            g2.fillOval(headX + 2, headY + 26, 7, 5);
        } else {
            g2.fillOval(headX + 29, headY + 15, 6, 5);
            if (barkAnim > 0) {
                g2.setColor(new Color(235, 95, 110));
                g2.fillOval(headX + 26, headY + 20, 8, 7);
            }
        }

        // 足
        g2.setColor(isBoss ? new Color(90, 60, 40) : new Color(195, 132, 74));
        int offset = (int) (Math.sin(legAnim * 0.25) * (isBoss ? 8 : 5));
        int legW = isBoss ? 14 : 9;
        int legH = isBoss ? 22 : 12;
        g2.fillRect(x + (isBoss ? 12 : 8) + offset, y + h - legH, legW, legH);
        g2.fillRect(x + w - (isBoss ? 28 : 16) - offset, y + h - legH, legW, legH);

        // セリフ演出
        if (!isBoss) {
            if (charmAnim > 0) {
                g2.setColor(new Color(255, 100, 150));
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                g2.drawString("すりすり♪", x, y - 18);
            } else if (happyAnim > 0) {
                g2.setColor(new Color(255, 140, 40));
                g2.setFont(new Font("SansSerif", Font.BOLD, 15));
                g2.drawString("わーい♪", x, y - 18);
            } else if (barkAnim > 0) {
                g2.setColor(new Color(50, 90, 180));
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                g2.drawString("ワン！", x + w, y - 16);
            }
        }
    }

    // メロメロゲージの描画
    private void drawMeroGauge(Graphics2D g2) {
        int gx = WIDTH / 2 - 150;
        int gy = 25;
        int gw = 300;
        int gh = 22;

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(gx, gy, gw, gh, 10, 10);

        int fillW = (int) (gw * (meroGauge / 100.0));
        g2.setColor(new Color(255, 105, 160));
        g2.fillRoundRect(gx, gy, fillW, gh, 10, 10);

        g2.setColor(new Color(180, 40, 90));
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(gx, gy, gw, gh, 10, 10);

        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        String label = bossDefeatedAnim ? "メロメロ完了！♥" : "メロメロ度: " + meroGauge + "% (Lv." + (bossesDefeated + 1) + ")";
        g2.drawString(label, gx + gw / 2 - 80, gy + 16);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameOver) return;

        legAnim++;
        if (charmAnim > 0) charmAnim--;
        if (happyAnim > 0) happyAnim--;
        if (barkAnim > 0) barkAnim--;

        // 背景演出の更新
        updateBackgroundEffects();

        // たまに自動で吠える
        nextBarkTimer--;
        if (nextBarkTimer <= 0) {
            barkAnim = 24;
            nextBarkTimer = 180 + random.nextInt(180);
        }

        // 重力とジャンプ処理
        if (isJumping) {
            dogY += dogVelY;
            dogVelY += 0.7;
            if (dogY >= GROUND_Y - dogHeight) {
                dogY = GROUND_Y - dogHeight;
                dogVelY = 0;
                isJumping = false;
                jumpCount = 0;
            }
        }

        // ハートの移動
        Iterator<Heart> hIt = hearts.iterator();
        while (hIt.hasNext()) {
            Heart h = hIt.next();
            h.y += h.vy;
            h.life--;
            if (h.life <= 0) hIt.remove();
        }

        // ボス出現判定
        if (!bossActive && score >= nextBossScore) {
            bossActive = true;
            bossX = WIDTH + 40;
            meroGauge = 0;
            bossDefeatedAnim = false;
            bossDefeatTimer = 0;
            bossAttackTimer = 0;
            nextBossAttackInterval = 40 + random.nextInt(35);
            objects.clear();
        }

        // ボス戦の進行
        if (bossActive) {
            if (bossDefeatedAnim) {
                bossDefeatTimer++;
                if (bossDefeatTimer % 8 == 0) {
                    hearts.add(new Heart(bossX + random.nextInt(bossWidth), bossY, -2.0));
                }
                if (bossDefeatTimer > 90) {
                    bossX += 6;
                    if (bossX > WIDTH + 50) {
                        bossActive = false;
                        bossesDefeated++;
                        charmGain = Math.max(4, 12 - bossesDefeated * 2);
                        score += 500;
                        nextBossScore = score + 300;
                    }
                }
            } else {
                if (bossX > bossTargetX) {
                    bossX -= 4;
                } else {
                    bossAttackTimer++;
                    if (bossAttackTimer >= nextBossAttackInterval) {
                        Kind attackKind = random.nextBoolean() ? Kind.STONE : Kind.BONE;
                        int yOffset = random.nextInt(3) * 18;
                        int spd = 8 + random.nextInt(3);
                        objects.add(new GameObject(bossX - 10, GROUND_Y - 28 - yOffset, 28, 28, spd, attackKind));
                        bossAttackTimer = 0;
                        nextBossAttackInterval = 35 + random.nextInt(40);
                    }
                }
            }
        } else {
            // 通常の散歩モード
            if (legAnim % 10 == 0) score++;
            spawnTimer++;
            if (spawnTimer >= nextSpawnInterval) {
                int roll = random.nextInt(100);
                if (roll < 25) {
                    int foodY = GROUND_Y - 55 - random.nextInt(95);
                    objects.add(new GameObject(WIDTH, foodY, 22, 16, 6, Kind.KCAL));
                } else if (roll < 50) {
                    int h = 24 + random.nextInt(20);
                    objects.add(new GameObject(WIDTH, GROUND_Y - h, 30, h, 6, Kind.STONE));
                } else if (roll < 70) {
                    int lift = random.nextBoolean() ? 0 : 18;
                    objects.add(new GameObject(WIDTH, GROUND_Y - 24 - lift, 30, 24, 6, Kind.BONE));
                } else if (roll < 86) {
                    int h = 26 + random.nextInt(18);
                    objects.add(new GameObject(WIDTH, GROUND_Y - h, 26, h, 6, Kind.TRASH));
                } else {
                    objects.add(new GameObject(WIDTH, GROUND_Y - 28, 28, 26, 7, Kind.SQUIRREL));
                }
                spawnTimer = 0;
                nextSpawnInterval = 45 + random.nextInt(45);
            }
        }

        // 移動と当たり判定
        Rectangle dogRect = new Rectangle(dogX + 5, dogY + 5, dogWidth - 10, dogHeight - 5);
        Iterator<GameObject> it = objects.iterator();
        while (it.hasNext()) {
            GameObject obj = it.next();
            obj.animTick++;
            obj.x -= obj.speed;
            Rectangle objRect = new Rectangle(obj.x, obj.y, obj.w, obj.h);

            if (dogRect.intersects(objRect)) {
                if (obj.isSnack()) {
                    score += 30;
                    happyAnim = 24;
                    hearts.add(new Heart(dogX + 20, dogY - 10, -1.5));
                    it.remove();
                } else {
                    gameOver = true;
                }
            } else if (obj.x + obj.w < 0) {
                it.remove();
            }
        }

        repaint();
    }

    private void updateBackgroundEffects() {
        // 木
        treeSpawnTimer--;
        if (treeSpawnTimer <= 0) {
            trees.add(new BgTree(WIDTH + 60, 75 + random.nextInt(55), random.nextBoolean()));
            treeSpawnTimer = 150 + random.nextInt(170);
        }
        Iterator<BgTree> tIt = trees.iterator();
        while (tIt.hasNext()) {
            BgTree t = tIt.next();
            t.x -= 2.0;
            if (t.x < -120) tIt.remove();
        }

        // 鳥
        birdSpawnTimer--;
        if (birdSpawnTimer <= 0) {
            int count = 1 + random.nextInt(3);
            int baseY = 55 + random.nextInt(110);
            double speed = 2.2 + random.nextDouble() * 1.4;
            for (int i = 0; i < count; i++) {
                birds.add(new BgBird(WIDTH + 20 + i * 28, baseY + (i % 2 == 0 ? 0 : 14), speed));
            }
            birdSpawnTimer = 240 + random.nextInt(260);
        }
        Iterator<BgBird> bIt = birds.iterator();
        while (bIt.hasNext()) {
            BgBird b = bIt.next();
            b.x -= b.speed;
            b.wingTick++;
            if (b.x < -60) bIt.remove();
        }

        // 風
        windSpawnTimer--;
        if (windSpawnTimer <= 0) {
            int count = 2 + random.nextInt(3);
            int baseY = 90 + random.nextInt(170);
            for (int i = 0; i < count; i++) {
                winds.add(new WindStreak(WIDTH + random.nextInt(80), baseY + i * 16, 45 + random.nextInt(45), 9.0 + random.nextDouble() * 3.0));
            }
            windSpawnTimer = 130 + random.nextInt(170);
        }
        Iterator<WindStreak> wIt = winds.iterator();
        while (wIt.hasNext()) {
            WindStreak w = wIt.next();
            w.x -= w.speed;
            if (w.x + w.length < -30) wIt.remove();
        }
    }

    // 甘える・じゃれつくアクション
    private void doCharmAction() {
        if (!bossActive || bossDefeatedAnim || bossX > bossTargetX + 20) return;

        charmAnim = 18;
        meroGauge = Math.min(100, meroGauge + charmGain);
        hearts.add(new Heart(dogX + dogWidth, dogY - 5, -2.0));
        hearts.add(new Heart(bossX + random.nextInt(60), bossY + 10, -1.8));

        if (meroGauge >= 100) {
            bossDefeatedAnim = true;
            happyAnim = 40;
            objects.clear();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_SPACE) {
            if (gameOver) {
                gameOver = false;
                score = 0;
                nextBossScore = 100;
                bossesDefeated = 0;
                charmGain = 12;
                bossActive = false;
                objects.clear();
                hearts.clear();
                winds.clear();
                dogY = GROUND_Y - dogHeight;
                isJumping = false;
                jumpCount = 0;
                happyAnim = 0;
                barkAnim = 0;
                nextSpawnInterval = 65;
            } else if (jumpCount < MAX_JUMPS) {
                isJumping = true;
                dogVelY = (jumpCount == 0) ? -11.5 : -10.5;
                jumpCount++;
            }
        } else if (code == KeyEvent.VK_E || code == KeyEvent.VK_ENTER) {
            doCharmAction();
        } else if (code == KeyEvent.VK_B) {
            barkAnim = 24;
        }
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame frame = new JFrame("お散歩わんこ 2D");
        DogWalkGame game = new DogWalkGame();
        frame.add(game);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setVisible(true);
    }
}
