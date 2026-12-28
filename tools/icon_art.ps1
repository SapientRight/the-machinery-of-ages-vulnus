param([string]$Out, [string]$Shot, [string]$Icons)
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Drawing; using System.Drawing.Drawing2D; using System.Drawing.Imaging;
public static class McBust {
  static Color H(string s) { return ColorTranslator.FromHtml(s); }
  static Color Lit(Color c, int d) { Func<int, int> k = v => Math.Max(0, Math.Min(255, v + d));
          return Color.FromArgb(255, k(c.R), k(c.G), k(c.B)); }
  // One face of a block: light on the top edge, shadow at the bottom, a little grain like the textures of the game.
  static void Block(Bitmap b, int x, int y, int w, int h, string colour, int seed) {
    var r = new Random(seed); var c = H(colour); int[] grain = { -9, 0, 0, 0, 0, 8 };
    for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int d = grain[r.Next(6)]; if (j == 0) d += 20; if (j == h - 1) d -= 22;
            if (i == w - 1) d -= 14; if (i == 0) d += 8; b.SetPixel(x + i, y + j, Lit(c, d)); } }
  static void P(Bitmap b, string c, params int[] xy) { for (int i = 0; i < xy.Length; i += 2) b.SetPixel(xy[i], xy[i + 1], H(c)); }
  // The picture has 18 by 18 pixels like every effect of the game.
  // Wrapped in a woollen blanket up to the chin, with marks of shivering on both sides.
  static Bitmap Freezing() {
    var b = new Bitmap(18, 18, PixelFormat.Format32bppArgb); string wool = "#4f6f86", band = "#c9b48a", fold = "#2c4152";
    Block(b, 5, 1, 8, 8, "#d29a3c", 11);
    P(b, "#7a4f17", 6,4, 7,3, 11,4, 10,3); P(b, "#f3ead2", 6,5, 11,5); P(b, "#3a2a1a", 7,5, 10,5);
    P(b, "#d8443a", 8,6, 9,6); P(b, "#a92e28", 8,7); P(b, "#8fd3ea", 9,7);
    Block(b, 2, 10, 14, 8, wool, 5); Block(b, 3, 9, 12, 2, wool, 6); Block(b, 4, 7, 1, 3, wool, 7); Block(b, 13, 7, 1, 3, wool, 8);
            Block(b, 3, 8, 1, 2, wool, 7); Block(b, 14, 8, 1, 2, wool, 7);
    for (int y = 11; y < 18; y++) for (int x = 2; x < 16; x++) { bool row = y == 12 || y == 15, col = x == 4 || x == 13 || x == 7
            || x == 10; if (row && col) P(b, "#d8c49a", x, y); else if (row || col) P(b, "#7f8f8c", x, y); }
    P(b, band, 5,9, 6,9, 7,10, 10,10, 11,9, 12,9, 4,8, 13,8);
            P(b, fold, 6,10, 7,11, 10,11, 11,10, 9,13, 9,14, 9,15, 9,16, 9,17, 5,10, 12,10);
    P(b, "#8a5f26", 7,9, 8,9, 9,9, 10,9); P(b, "#d29a3c", 8,11, 9,11, 8,12); P(b, "#a8742c", 9,12, 8,10, 9,10);
    for (int x = 3; x < 16; x += 2) b.SetPixel(x, 17, Color.Transparent);
    P(b, "#8fd3ea", 2,1, 1,2, 2,3, 1,4, 2,5, 15,1, 16,2, 15,3, 16,4, 15,5); P(b, "#c9eef8", 9,8);
    return b; }
  // The head hangs, the eyes are nearly shut, the shoulders have dropped.
  static Bitmap Tired() {
    var b = new Bitmap(18, 18, PixelFormat.Format32bppArgb); string cloth = "#6d7266", sleeve = "#5f6459";
    Block(b, 5, 10, 8, 8, cloth, 3); Block(b, 2, 12, 3, 6, sleeve, 5); Block(b, 13, 12, 3, 6, sleeve, 7); P(b, sleeve, 4,11, 13,11);
    for (int y = 12; y < 18; y++) { P(b, "#3f433a", 4, y); P(b, "#3f433a", 13, y); }
    Block(b, 5, 12, 3, 5, "#c4433a", 21); Block(b, 10, 12, 3, 5, "#c4433a", 23); P(b, "#7d211e", 6,14, 6,15, 11,14, 11,15);
            P(b, cloth, 5,12, 12,12, 7,16, 10,16);
    P(b, "#e7e3d4", 8,11, 9,11); P(b, "#e7e3d4", 8,12, 9,12); P(b, "#3f433a", 8,13, 9,13, 8,14, 9,14, 8,15, 9,15);
    Block(b, 5, 2, 8, 8, "#8a8f80", 11); for (int x = 5; x < 13; x++) P(b, "#2c2f28", x, 10);
    P(b, "#5b6054", 7,4, 6,5, 10,4, 11,5); P(b, "#2f332b", 6,6, 7,6, 10,6, 11,6); P(b, "#6a5a68", 6,7, 7,7, 10,7, 11,7);
    P(b, "#3b2e2c", 8,8, 9,8); P(b, "#5a4a46", 8,9, 9,9); P(b, "#c9eef8", 12,3); P(b, "#8fd3ea", 12,4, 5,6);
    return b; }
  static void Frame(Graphics g, float x, float y, int z) { Action<string, int, int, int, int> r =
          (c, i, j, w, h) => { using (var s = new SolidBrush(H(c))) g.FillRectangle(s, x + i * z, y + j * z, w * z, h * z); };
    r("#000000", 1, 0, 22, 24); r("#000000", 0, 1, 24, 22); r("#5b5b5b", 1, 1, 22, 22); r("#212121", 2, 2, 20, 20); }
  static void Put(Graphics g, Bitmap b, int x, int y, int z) { Frame(g, x, y, z);
          for (int j = 0; j < 18; j++) for (int i = 0; i < 18; i++) { var c = b.GetPixel(i, j);
          if (c.A > 0) using (var s = new SolidBrush(c)) g.FillRectangle(s, x + (3 + i) * z, y + (3 + j) * z, z, z); } }
  static readonly string Cloth = "#6d7266", Sleeve = "#5f6459", Seam = "#3f433a";
  static Bitmap New() { return new Bitmap(18, 18, PixelFormat.Format32bppArgb); }
  static void Body(Bitmap b, int top, int arms) { Block(b, 5, top, 8, 18 - top, Cloth, 3); Block(b, 1, arms, 4, 18 - arms, Sleeve, 5);
          Block(b, 13, arms, 4, 18 - arms, Sleeve, 7); for (int y = arms; y < 18; y++) { P(b, Seam, 4, y); P(b, Seam, 13, y); } }
  static void Head(Bitmap b, int x, int y, string skin) { Block(b, x, y, 8, 8, skin, 11); }
  // Arms crossed over the chest, each hand on the other shoulder.
  static void Hug(Bitmap b, string skin, string hand) {
    Body(b, 9, 10); Block(b, 2, 12, 11, 2, "#7a7f73", 13); Block(b, 5, 14, 11, 2, "#6a6f63", 17);
            P(b, skin, 12,12, 13,12, 12,13, 13,13); P(b, hand, 14,12, 14,13); P(b, skin, 4,14, 5,14, 4,15, 5,15); P(b, hand, 3,14, 3,15);
    for (int x = 3; x < 12; x++) P(b, "#454a40", x, 16); }
  // Chilled: hugs itself, blue nose and lips, breath in the air.
  static Bitmap Chilled() {
    var b = New(); Hug(b, "#9fb6c4", "#7f98a8"); Head(b, 5, 1, "#9fb6c4");
    P(b, "#4a6070", 6,4, 7,3, 11,4, 10,3); P(b, "#e9f3f7", 6,5, 11,5); P(b, "#26333c", 7,5, 10,5); P(b, "#6d9cc0", 8,6, 9,6);
            P(b, "#f2f6f8", 7,7, 9,7); P(b, "#37506a", 8,7, 10,7);
    P(b, "#8fd3ea", 2,2, 1,3, 2,4, 1,5, 2,6, 15,2, 16,3, 15,4, 16,5, 15,6); return b; }
  // Hypothermia: rime on hair and shoulders, blue hands.
  static Bitmap Freeze() {
    var b = New(); Hug(b, "#6fa3cc", "#4d7fa8"); Head(b, 5, 1, "#7fb0d2");
    P(b, "#f4fbfe", 5,1, 6,1, 7,1, 8,1, 9,1, 10,1, 11,1, 12,1, 5,2, 7,2, 8,2, 11,2, 12,2, 8,3, 1,10, 2,10, 3,10, 14,10, 15,10, 16,10,
            2,11, 15,11); P(b, "#c4e4f2", 6,2, 9,2, 10,2, 12,3, 5,3);
    P(b, "#2f5474", 6,5, 7,4, 10,4, 11,5); P(b, "#e6f3f9", 6,6, 11,6); P(b, "#1f3346", 7,6, 10,6); P(b, "#f4fbfe", 8,6, 9,6, 8,7);
            P(b, "#28486a", 7,8, 8,8, 9,8, 10,8); P(b, "#dbeef6", 8,8);
    P(b, "#c9eef8", 2,3, 2,4, 2,5, 1,4, 3,4, 15,3, 15,4, 15,5, 14,4, 16,4); return b; }
  // Severe: the shivering has stopped, eyes shut, half of the man is ice.
  static Bitmap Frozen() {
    var b = New(); Body(b, 10, 11); Head(b, 5, 2, "#8fb9d6");
    P(b, "#f4fbfe", 5,2, 6,2, 7,2, 8,2, 9,2, 10,2, 11,2, 12,2, 5,3, 6,3, 8,3, 9,3, 12,3); P(b, "#28486a", 6,6, 7,6, 10,6, 11,6);
            P(b, "#c4e4f2", 7,7, 11,7); P(b, "#28486a", 8,8, 9,8);
    string[] ice = { "#8fd3ea", "#b5e4f3", "#6fb9d8" }; var r = new Random(4);
            int[] rim = { 13, 12, 13, 12, 11, 12, 13, 14, 13, 12, 11, 12, 11, 12, 13, 12 };
    for (int x = 1; x < 17; x++) for (int y = rim[x - 1]; y < 18; y++) P(b, y == rim[x - 1] ? "#f4fbfe" : ice[r.Next(3)], x, y);
    P(b, "#f4fbfe", 4,14, 5,15, 6,16, 11,14, 12,15, 3,16, 14,15); P(b, "#4f98ba", 8,14, 8,15, 9,16, 9,17, 15,14, 2,15);
    P(b, "#c4e4f2", 5,10, 7,10, 7,11, 10,10, 12,10); return b; }
  static void Sun(Bitmap b, bool strong) { string c = strong ? "#ff9a2e" : "#f2c14a", l = strong ? "#ffd34f"
          : "#fbe58a"; P(b, l, 15,1, 16,1, 15,2, 16,2); P(b, c, 14,1, 14,2, 15,0, 16,0, 17,1, 17,2, 15,3, 16,3, 13,0, 13,4, 17,4); }
  // Worn out by heat: red cheeks, open mouth, sweat, sun above.
  static Bitmap Sweating() {
    var b = New(); Body(b, 10, 11); Head(b, 4, 2, "#dd8a4a"); Sun(b, false);
    P(b, "#7a3f17", 5,5, 6,4, 10,5, 9,4); P(b, "#3a2015", 5,6, 6,6, 9,6, 10,6); P(b, "#d0503a", 5,7, 10,7, 4,7, 11,7);
            P(b, "#4a1a18", 7,8, 8,8, 7,9, 8,9); P(b, "#d86a66", 8,9);
    P(b, "#c9eef8", 4,3, 11,4, 13,8); P(b, "#6cc0e4", 4,4, 11,5, 13,9, 2,8, 2,9);
            P(b, "#4f5449", 7,12, 8,12, 9,12, 10,12, 7,13, 8,13, 9,13, 10,13, 8,14, 9,14); return b; }
  // Heat stroke: glowing head, eyes rolled, steam.
  static Bitmap Stroke() {
    var b = New(); Body(b, 10, 12); Head(b, 5, 2, "#c93a2c");
    P(b, "#f0683f", 6,3, 7,3, 8,3, 9,3, 10,3, 6,4, 11,3); P(b, "#6a1712", 6,5, 7,4, 10,4, 11,5); P(b, "#4a100d", 6,6, 7,6, 10,6, 11,6);
            P(b, "#8f221a", 6,7, 7,7, 10,7, 11,7); P(b, "#3d0d0c", 8,8, 9,8, 8,9); P(b, "#f08a80", 9,9, 9,10);
            P(b, "#c9eef8", 5,8, 12,5); P(b, "#6cc0e4", 5,9, 12,6);
    P(b, "#ffb03a", 2,7, 1,6, 2,5, 1,4, 2,3, 15,7, 16,6, 15,5, 16,4, 15,3); P(b, "#ff7a2a", 2,8, 15,8);
            P(b, "#e9e2d6", 7,0, 8,1, 10,0, 10,1);
    P(b, "#a8433a", 7,10, 8,10, 10,10); return b; }
  // Upset stomach: both hands on the belly.
  static void Belly(Bitmap b, string skin, bool bad) {
    Block(b, 5, 9, 8, 9, Cloth, 3); Block(b, 1, 10, 4, 6, Sleeve, 5); Block(b, 13, 10, 4, 6, Sleeve, 7);
    Block(b, 6, 12, 6, 5, bad ? "#7d9a34" : "#c9902f", 19); P(b, bad ? "#4d6320" : "#8a5c18", 7,14, 8,13, 9,14, 10,15, 8,15);
            Block(b, 3, 14, 4, 2, Sleeve, 23); Block(b, 11, 14, 4, 2, Sleeve, 25); P(b, skin, 7,14, 7,15, 10,14, 10,15); }
  static Bitmap Ache() {
    var b = New(); Belly(b, "#d29a3c", false); Head(b, 5, 1, "#cfa050");
    P(b, "#6f4a16", 6,4, 7,3, 10,3, 11,4); P(b, "#f3ead2", 6,5, 11,5); P(b, "#3a2a1a", 7,5, 10,5);
            P(b, "#6b4a1c", 7,7, 8,7, 9,7, 10,7, 7,8); return b; }
  // Food poisoning: green face, cheeks full, hand on the belly.
  static Bitmap Poisoned() {
    var b = New(); Belly(b, "#94ad4a", true); Head(b, 5, 1, "#8fa845");
    P(b, "#4d5f1f", 6,4, 7,4, 10,4, 11,4); P(b, "#2b3512", 6,5, 7,5, 10,5, 11,5); P(b, "#b7cc6b", 5,6, 6,6, 11,6, 12,6, 5,7, 12,7);
            P(b, "#3a4718", 7,7, 9,7); P(b, "#5a6f22", 8,7, 10,7, 8,6);
    P(b, "#a9cf4a", 2,6, 3,5, 2,4, 3,3, 15,6, 14,5, 15,4, 14,3); P(b, "#c9eef8", 11,2); P(b, "#8fd3ea", 11,3); return b; }
  // Concussion: bandage round the head, stars above, eyes that do not match.
  static Bitmap Dazed() {
    var b = New(); Body(b, 11, 12); Head(b, 5, 3, "#d29a3c");
    for (int x = 5; x < 13; x++) { P(b, x % 3 == 0 ? "#cfc8b4" : "#ece7d8", x, 4); P(b, "#cfc8b4", x, 5); } P(b, "#b8322c", 10,4, 11,4,
            11,5); P(b, "#ece7d8", 4,5, 3,6);
    P(b, "#f6efdc", 6,7, 7,7, 10,7, 11,7, 6,6, 7,6); P(b, "#2e2118", 7,6, 10,7); P(b, "#7a4f17", 8,9, 9,9, 7,10, 10,9);
    P(b, "#ffd84a", 2,4, 1,5, 2,5, 3,5, 2,6, 15,2, 14,3, 15,3, 16,3, 15,4, 6,1, 16,8); P(b, "#fff3b0", 2,5, 15,3);
            P(b, "#b89a34", 3,2, 4,1, 8,0, 10,0, 12,1, 16,6, 1,8); return b; }
  public static void All(string file, string shot, string icons) {
    string[] names = { "hypothermia_1", "hypothermia_2", "hypothermia_3", "heat_1", "heat_2", "food_poisoning_1", "food_poisoning_2",
            "concussion_1", "cold_1", "cold_2" };
    Bitmap[] all = { Chilled(), Freeze(), Frozen(), Sweating(), Stroke(), Ache(), Poisoned(), Dazed(), Freezing(), Tired() };
    using (var o = new Bitmap(1290, 600)) using (var g = Graphics.FromImage(o)) using (var im = new Bitmap(shot)) {
      g.Clear(H("#2b2e33"));
      for (int i = 0; i < 10; i++) { Put(g, all[i], 20 + i % 5 * 180, 20 + i / 5 * 180, 7);
              all[i].Save(icons + "\\" + names[i] + ".png", ImageFormat.Png); }
      g.DrawImage(im, new Rectangle(930, 20, 340, 560), new Rectangle(im.Width - 540, 60, 340, 560), GraphicsUnit.Pixel);
      for (int i = 0; i < 10; i++) { Put(g, all[i], 1270 - 75 * (1 + i / 5), 23 + i % 5 * 78, 3); Put(g, all[i], 20 + i * 90, 420, 3); }
      o.Save(file, ImageFormat.Png); } }
  const string Blood = "#c2261f", Dark = "#7d1512", Wet = "#e2483c";
  static void Eyes(Bitmap b, int y, string white, string dark) { P(b, white, 6,y, 11,y); P(b, dark, 7,y, 10,y); }
  // Wounds need no person: a patch of skin like the face of a block, and the wound on it. A cut runs from the upper left.
  static Bitmap Skin(string colour, int height) { var b = New(); Block(b, 1, 1, 16, height, colour, 11); return b; }
  static void Cut(Bitmap b, int x, int y, int length, int width, string rim, string deep) {
    for (int i = 0; i < length; i++) { int half = i == 0 || i == length - 1 ? 0
            : width; for (int k = -half; k <= half; k++) P(b, k == -half || k == half ? rim : deep, x + i, y + i * 2 / 3 + k); } }
  static void Run(Bitmap b, int x, int from, int to) { for (int y = from; y <= to; y++) P(b, y == to ? Wet : y == from ? Dark
          : Blood, x, y); }
  // One thin cut and a drop.
  static Bitmap Bleed1() { var b = Skin("#d29a3c", 12); Cut(b, 4, 4, 9, 0, Blood, Blood); P(b, "#e8b866", 5,3, 7,4, 8,5, 10,6);
          P(b, Dark, 7,6, 8,6, 9,7); Run(b, 9, 8, 10); P(b, Blood, 9,12, 9,13, 8,14, 9,14, 10,14, 7,15, 8,15, 9,15, 10,15, 11,15, 7,16,
          8,16, 9,16, 10,16, 11,16, 8,17, 9,17, 10,17); P(b, "#f08a7c", 8,15); P(b, Dark, 11,16, 10,17, 9,17); return b; }
  // An open gash that runs over the edge.
  static Bitmap Bleed2() { var b = Skin("#d29a3c", 12); Cut(b, 3, 3, 12, 1, Blood, Dark); P(b, "#e8b866", 4,1, 7,3, 10,5);
          Run(b, 6, 7, 13); Run(b, 9, 9, 16); Run(b, 10, 9, 12); Run(b, 12, 10, 14); P(b, Wet, 5,5, 8,7); return b; }
  // Pale skin, the gash wide open, blood all over it and a pool below.
  static Bitmap Bleed3() {
    var b = Skin("#dccfb8", 13); int[] low = { 7, 13, 9, 15, 16, 12, 16, 16, 14, 16, 16, 13, 16, 11 };
    for (int x = 2; x < 16; x++) { int top = 2 + (x - 2) * 2 / 3;
            for (int y = top; y <= low[x - 2]; y++) P(b, x % 3 == 1 ? "#a01c17" : Blood, x, y); P(b, Wet, x, low[x - 2]); }
    Cut(b, 2, 3, 14, 1, Blood, "#4a0c0a"); P(b, "#4a0c0a", 6,7, 7,7, 8,8, 9,9, 10,9);
    for (int x = 2; x < 17; x++) P(b, x % 4 == 0 ? Wet : Dark, x, 17); for (int x = 4; x < 15; x++) P(b, Blood, x, 16); return b; }
  // Infected: the same cut, with a rim that grows and changes colour. round is how far it reaches.
  static void Rim(Bitmap b, double round, string colour, int seed) {
    var r = new Random(seed); for (int y = 1; y < 17; y++) for (int x = 1; x < 17;
            x++) { double along = Math.Max(0, Math.Min(8, x - 5)),
            d = Math.Sqrt(Math.Pow(x - 5 - along, 2) + Math.Pow(y - 6 - along * 2 / 3, 2));
            if (d < round + r.NextDouble() * 1.2 - 0.6) b.SetPixel(x, y, Lit(H(colour), r.Next(-8, 9))); } }
  static Bitmap Sore1() { var b = Skin("#d29a3c", 16); Rim(b, 2.2, "#dc7a58", 5); Cut(b, 5, 6, 9, 0, Dark, Dark);
          P(b, Blood, 7,8, 9,9, 11,11); return b; }
  static Bitmap Sore2() { var b = Skin("#d29a3c", 16); Rim(b, 4.4, "#d9604a", 5); Rim(b, 2.6, "#c43a34", 6);
          Cut(b, 4, 5, 11, 1, "#ecd968", Dark); P(b, "#b9c24a", 7,8, 10,10); return b; }
  static Bitmap Sore3() { var b = Skin("#d2804a", 16); Rim(b, 6.2, "#d4503e", 5); Rim(b, 3.6, "#a82c2c", 6);
          Cut(b, 4, 5, 11, 1, "#d8cf5a", "#6d8a2e"); P(b, "#ecd968", 6,8, 9,10, 9,11, 9,12); P(b, "#b9c24a", 12,12, 12,13, 6,9);
          P(b, "#f6efb0", 5,5, 10,8); return b; }
  static Bitmap Sore4() {
    var b = Skin("#a3948c", 16); string vein = "#5a2c48"; P(b, vein, 2,2, 3,3, 3,4, 2,5, 1,6, 7,1, 7,2, 8,3, 8,4, 12,1, 12,2, 11,3,
            11,4, 12,5, 15,4, 14,5, 14,6, 16,8, 15,8, 2,9, 3,9, 1,10, 3,12, 4,11, 2,13, 2,14, 6,12, 6,13, 7,14, 7,15, 10,14, 10,15,
            11,16, 15,14, 16,15, 14,13);
    Rim(b, 3.9, "#6a3452", 5); Rim(b, 2.4, "#3a1c30", 6); Cut(b, 4, 5, 11, 1, "#7f8a2c", "#120a10"); P(b, "#a8b83e", 6,7, 11,11);
            return b; }
  // The virus: the skin of a zombie spreads over the face, from the side of the bite.
  static void Turn(Bitmap b, int y, Func<int, int, bool> gone, int seed) {
    var r = new Random(seed); string[] z = { "#4f7d3a", "#5b8c43", "#4a7436", "#679a4c" };
    for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) if (gone(i, j)) { var c = H(z[r.Next(4)]);
            b.SetPixel(5 + i, y + j, Lit(c, j == 0 ? 16 : j == 7 ? -20 : 0)); }
    for (int j = 0; j < 8; j++) for (int i = 1; i < 8; i++) if (!gone(i, j) && gone(i - 1, j)) P(b, "#6b5a2a", 5 + i, y + j); }
  static void Arm(Bitmap b, int x, bool left) { Block(b, x, 13, 4, 5, "#4f7d3a", left ? 41 : 43);
          P(b, "#2f4a24", x, 12, x + 1, 12, x + 3, 12); }
  static Bitmap Virus1() {
    var b = New(); Body(b, 9, 10); Head(b, 5, 1, "#cfa25a"); Turn(b, 1, (i, j) => i + (7 - j) < 4, 3);
    P(b, "#7a5a24", 6,4, 7,3, 10,3, 11,4); P(b, "#f3ead2", 6,5, 11,5); P(b, "#3a2a1a", 7,5, 10,5);
            P(b, "#7a5a68", 6,6, 7,6, 10,6, 11,6); P(b, "#4a2a1c", 8,7, 9,7);
    P(b, Dark, 5,10, 6,10, 7,10, 8,11); P(b, Blood, 5,11, 6,11, 7,11, 8,12, 5,12, 7,12, 5,13, 5,15); P(b, "#3f6b30", 6,9, 7,9, 9,10, 9,11);
    P(b, "#b9c47a", 14,7, 15,6, 15,8, 16,7); return b; }
  static Bitmap Virus2() {
    var b = New(); Body(b, 9, 10); Head(b, 5, 1, "#c4a468"); int[] edge = { 3, 4, 3, 4, 4, 5, 4, 5 }; Turn(b, 1, (i, j) => i < edge[j], 3);
    P(b, "#2f4a24", 6,4, 7,4); P(b, "#0f140c", 6,5); P(b, "#c4302a", 7,5); P(b, "#7a5a24", 10,3, 11,4); P(b, "#3a2a1a", 10,5);
            P(b, "#f3ead2", 11,5); P(b, "#7a5a68", 10,6, 11,6); P(b, "#1c2616", 7,7, 8,7); P(b, "#4a2a1c", 9,7, 10,7);
    Arm(b, 1, true); P(b, Dark, 5,10, 6,10, 7,10, 8,11); P(b, Blood, 5,11, 6,11, 7,11, 8,12, 5,12, 7,12, 7,13, 7,15);
            P(b, "#3f6b30", 8,11, 9,12, 6,9, 8,13, 6,13); return b; }
  static Bitmap Virus3() {
    var b = New(); Body(b, 9, 10); Head(b, 5, 1, "#b8a878"); Turn(b, 1, (i, j) => !(i > 4 && j > 1 && j < 6 || i == 7 && j == 1), 3);
    P(b, "#2f4a24", 6,4, 7,4, 9,2); P(b, "#0f140c", 6,5); P(b, "#e0342c", 7,5); P(b, "#3a2a1a", 10,5); P(b, "#f3ead2", 11,5);
            P(b, "#6a5a58", 10,4, 11,4); P(b, "#16200f", 7,7, 8,7, 9,7, 10,7); P(b, "#d8d2b8", 8,8, 10,8); P(b, Blood, 9,8, 9,9, 7,8);
    Arm(b, 1, true); Arm(b, 13, false); P(b, Blood, 5,10, 7,11, 9,10, 9,11); P(b, Dark, 6,11, 6,12, 9,12);
            P(b, "#4f7d3a", 8,14, 9,14, 9,15, 10,15, 11,12, 6,14); P(b, "#2f4a24", 8,15, 10,14); return b; }
  public static void Third(string file, string shot, string icons) {
    string[] names = { "bleeding_1", "bleeding_2", "bleeding_3", "virus_1", "virus_2", "virus_3", "infection_1", "infection_2",
            "infection_3", "infection_4" };
    Bitmap[] all = { Bleed1(), Bleed2(), Bleed3(), Virus1(), Virus2(), Virus3(), Sore1(), Sore2(), Sore3(), Sore4() };
    using (var o = new Bitmap(1330, 560)) using (var g = Graphics.FromImage(o)) using (var im = new Bitmap(shot)) {
      g.Clear(H("#2b2e33"));
      for (int i = 0; i < 10; i++) { int row = i / 6, col = i % 6; Put(g, all[i], 20 + col * 180, 20 + row * 180, 7);
              Put(g, all[i], 20 + i * 90, 410, 3); all[i].Save(icons + "\\" + names[i] + ".png", ImageFormat.Png); }
      g.DrawImage(im, new Rectangle(1100, 20, 210, 520), new Rectangle(im.Width - 410, 60, 210, 520), GraphicsUnit.Pixel);
      for (int i = 0; i < 3; i++) { Put(g, all[i], 1310 - 75, 23 + i * 78, 3); Put(g, all[i + 3], 1310 - 150, 23 + i * 78, 3); }
      o.Save(file, ImageFormat.Png); } }
}
'@
[McBust]::All("$Out.first.png", $Shot, $Icons)
[McBust]::Third($Out, $Shot, $Icons)
