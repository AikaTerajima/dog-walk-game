<img width="1014" height="540" alt="犬散歩" src="https://github.com/user-attachments/assets/23cbdf8f-faa8-4872-9ad8-0db591843db2" />
# お散歩わんこ 2D (DogWalkGame)

Eclipse + JDK 21（Swing）で作成した 2D 横スクロールアクションゲームです。  
ブラウザで手軽に共有できるよう、HTML5 Canvas への移植版（`web/index.html`）も用意しています。

## ファイル構成
- Java Swing 版（本体）: `src/DogWalkGame.java`
- ブラウザ移植版: `web/index.html`

## ブラウザで遊ぶ（GitHub Pages）
- 2D版（HTML5 Canvas）: https://aikaterajima.github.io/dog-walk-game/web/
- 3D版（Three.js）: https://aikaterajima.github.io/dog-walk-game/web/index3d.html

## 主な実装・工夫した点
- `javax.swing.Timer` による約60FPSループと2段ジャンプ物理演算
- `enum Kind` によるおやつ・障害物（石、骨、ゴミ、リス）の種別管理
- ボス戦のメロメロゲージ演出と、撃破回数に応じた上昇値減衰
- 木・鳥・風の背景レイヤーと、しっぽ振り・喜び・吠えアニメーション

## 実行方法（Java 21）
```bash
javac -encoding UTF-8 -d bin src/DogWalkGame.java
java -cp bin DogWalkGame
```

##　操作方法
Space（×2）: 2段ジャンプ / ゲームオーバー時のリスタート
E / Enter: ボス戦での甘える・じゃれつくアクション
B: 吠える
