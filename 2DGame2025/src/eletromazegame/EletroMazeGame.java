package eletromazegame;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ByteLookupTable;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.awt.image.LookupOp;
import java.awt.image.RescaleOp;
import java.awt.image.WritableRaster;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.util.ArrayList;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;

import cglib2d.shapes.Arrow;
import cglib2d.utilities.Utils;


public class EletroMazeGame extends JFrame {

	public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {

            EletroMazeGame frame = new EletroMazeGame();
            frame.setTitle("Eletro MazeGame");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            GamePanel panel = new GamePanel();
            
            //Add de toolBar
            JToolBar toolBar = new JToolBar();
            JButton resetButton = new JButton("Reset Player");
            toolBar.add(resetButton);
            frame.add(toolBar, BorderLayout.NORTH);
            
            resetButton.addActionListener(e -> { panel.resetPlayer();
            panel.requestFocusInWindow();
            });
            
            
            //Add de Painel
            frame.getContentPane().add(panel, BorderLayout.CENTER);

            
            //Add menu
            JMenuBar menuBar = new JMenuBar();
            JMenu menu = new JMenu("Menu");
            JMenuItem printItem = new JMenuItem("Print");
            JMenuItem exitItem = new JMenuItem("Exit");

            menu.add(printItem);
            menu.add(exitItem);
            menuBar.add(menu);
            frame.setJMenuBar(menuBar);

            printItem.addActionListener(e -> panel.printGame());
            exitItem.addActionListener(e -> System.exit(0));
            
            JButton printButton = new JButton("Print");
            frame.getContentPane().add(printButton, BorderLayout.SOUTH);

            printButton.addActionListener(e -> panel.printGame());

            panel.pj = PrinterJob.getPrinterJob();
            panel.pj.setPrintable(panel);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setResizable(false);
            frame.setVisible(true);
            
            panel.requestFocusInWindow();  //Para meter o focus na tela para o teclado funcionar 
        });

	}

	public EletroMazeGame() {
		
	}

}

class GamePanel extends JPanel implements Printable, Runnable, KeyListener, MouseListener, MouseMotionListener {

	// ==============================
	// 		VARIÁVEIS DE JOGO
	// ==============================

	// ========== Player ==========

	// Shape para player
	BufferedImage player;

	// Criacao de variavel para guardar os bounds no drawGraphics
	Rectangle2D playerBounds;

	// Affinetrnasform para a player
	AffineTransform at1 = new AffineTransform();

	// Posicao de player em variaveis
	double playerX = 100;
	double playerY;
	
	// Para movimento de teclado 
	boolean upPressed = false;
	boolean downPressed = false;
	boolean leftPressed = false;
	boolean rightPressed = false;
	int speed = 3; // velocidade do jogador

	
	// ========== Imagens Modificadas ==========
	BufferedImage imgModificada1;
	BufferedImage imgModificadaPapagaio1;
	BufferedImage imgModificadaPapagaio2;
	BufferedImage imgModificadaPapagaio3;
	
	
	// ========== Imagem criada por nos Topico 14 ==========
	BufferedImage proceduralImage;


	// ========== Ventoinha ==========

	// Shape para a ventoinha
	Shape rectVent1 = null;
	Shape rectVent2 = null;

	// Affinetrnasform para a ventoinha
	AffineTransform at = new AffineTransform();

	// Ângulo de rotação da ventoinha
	int angle = 45;

	// ========== Cenário e colisões ==========

	// Array list para guardar todos os shapes nos quais deverao ter colisao
	ArrayList<Shape> obstacles = new ArrayList<>();

	//
	TexturePaint tp1 = null;
	
	// ========= Imagem para utilizar de fundo =========
	BufferedImage metalTexture;
	
	
	// ========== Controlo do rato ==========

	// Criacao da variavel para guardar botao pressionado
	boolean selectedB1 = false;

	// Coordenadas iniciais do clique
	int firstX = 0;
	int firstY = 0;

	// Diferença de movimento entre frames
	int deltaX = 0;
	int deltaY = 0;
	

	// ====== Movimento vertical do TransformedObstacleEllipRect ======
	
	double ObsY = 0;            // altura no momento
	double ObsSpeed = 1.5;      // velocidade
	boolean fanMovingDown = true; // direção (true = a descer)

	
	// ========== Vitoria ou finalizacaodo jogo ==========
	
	BufferedImage trophyImage;   
	Rectangle2D trophyBounds;      
	boolean gameWon = false;

	
	// ========== Para imprimir o jogo ==========
	
	PrinterJob pj;
	
	
	// ========== Outros controlos ==========

	Thread thread = null;

	public GamePanel() {

		setPreferredSize(new Dimension(1400, 600));
		setBackground(Color.LIGHT_GRAY);
		
		setFocusable(true);
		requestFocusInWindow();
		addKeyListener(this);

		addMouseListener(this);
		addMouseMotionListener(this);

	    // Esperar que o painel seja mostrado antes de inicializar (FAZEMOS ISTO PARA CALCULAR BEM A POSICAO DO PLAYER)
	    SwingUtilities.invokeLater(() -> {
	        initializeGameElements();
	        initializeObstacles();

	        thread = new Thread(this);
	        thread.start();
	    });

	}

	private void initializeGameElements() {

		playerY = getPreferredSize().height - 65;

		playerBounds = new Rectangle2D.Double(playerX, playerY, 1, 1);

		// Criar Player/Faísca

		try {
			player = ImageIO.read(getClass().getResourceAsStream("/images/energy.png"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		//Guardar a imagem da Faisca noutra varival para modficar
		try { 
			imgModificada1 = ImageIO.read(getClass().getResourceAsStream("/images/energy.png")); 
			imgModificada1 = inverterCores(imgModificada1);
		} catch (IOException e) { 
			e.printStackTrace(); 
		}
		
		//Guardar a imagem dos papagaios numa varival para modficar
		
		try {
			imgModificadaPapagaio1 = ImageIO.read(getClass().getResourceAsStream("/images/papagaio.png"));
		    if (imgModificadaPapagaio1.getType() == BufferedImage.TYPE_BYTE_INDEXED) {
		    	imgModificadaPapagaio1 = convertToARGB(imgModificadaPapagaio1);
		    }
			imgModificadaPapagaio1 = brightenImage(imgModificadaPapagaio1);
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		try {
			imgModificadaPapagaio2 = ImageIO.read(getClass().getResourceAsStream("/images/papagaio.png"));
		    if (imgModificadaPapagaio2.getType() == BufferedImage.TYPE_BYTE_INDEXED) {
		    	imgModificadaPapagaio2 = convertToARGB(imgModificadaPapagaio2);
		    }
			imgModificadaPapagaio2 = smoothImage(imgModificadaPapagaio2);
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		try {
			imgModificadaPapagaio3 = ImageIO.read(getClass().getResourceAsStream("/images/papagaio.png"));
		    if (imgModificadaPapagaio3.getType() == BufferedImage.TYPE_BYTE_INDEXED) {
		    	imgModificadaPapagaio3 = convertToARGB(imgModificadaPapagaio3);
		    }
			imgModificadaPapagaio3 = toGrayScale(imgModificadaPapagaio3);
		} catch (IOException e) {
			e.printStackTrace();
		}
	
		try {
		    trophyImage = ImageIO.read(getClass().getResourceAsStream("/images/trophyGame.png"));
		} catch (IOException e) {
		    e.printStackTrace();
		}
		
		//Guardar a imagem do metal
	    try {
	        metalTexture = ImageIO.read(getClass().getResource("/images/metal.png"));
	    } catch (IOException e) {
	        e.printStackTrace();
	    }
		
		

		// Definir posição e tamanho do objetivo
		trophyBounds = new Rectangle2D.Double(1325, getHeight() - 100, 50, 50);
		
	    // Criação da imagem procedural
	    int width = 200;  // largura da imagem
	    int height = 200; // altura da imagem
	    proceduralImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

	    // Percorrer todos os pixels um a um da imagem
	    for (int y = 0; y < height; y++) {          // linha 1: percorre todas as linhas
	        for (int x = 0; x < width; x++) {       // linha 2: percorre todas as colunas
	            int r = (x * 255) / width;          // linha 3: vermelho cresce da esquerda para a direita
	            int g = (y * 255) / height;         // linha 4: verde cresce de cima para baixo
	            int b = 128;                         // linha 5: azul constante
	            int a = 255;                         // linha 6: opacidade total
	            int color = (a << 24) | (r << 16) | (g << 8) | b; // linha 7: combina ARGB
	            proceduralImage.setRGB(x, y, color);               // linha 8: define pixel
	        }
	    }

		
	}

	private void initializeObstacles() {
		// cria apenas as formas básicas que não dependem do drawGraphics()
		rectVent1 = new Rectangle2D.Double(0, 0, 0, 0);
		rectVent2 = new Rectangle2D.Double(0, 0, 0, 0);

		// evita nulls
		obstacles = new ArrayList<>();
	}

	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g;

		drawGraphics(g2);

	}

	@Override
	public void run() {
		while (thread != null) {

			// Update
			scenarioUpdate();

			// Draw
			repaint();

			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

	}

	public void drawGraphics(Graphics2D g2) {
		
	    // Atualiza formas / obstacles (cria os Rectangle2D, Area, etc.)
	    updateObstacles();

	    // Desenha o cenário (rects, setinha, elipse+subtracao, rect branco)
	    drawScenario(g2);

	    // Desenha a ventoinha (com rotação)
	    drawFan(g2);

	    // Desenha o player e actualiza playerBounds
	    drawPlayer(g2);
	    
	    //Desenhar Imagem modificada
	    drawModifiedImage(g2);
	    
	    drawModifiedImage1(g2);
	    
	    drawModifiedImage2(g2);
	    
	    drawModifiedImage3(g2);
	    
	 // Desenhar a imagem procedural do topico 14
	    if (proceduralImage != null) {
	        g2.drawImage(proceduralImage, 0, 300, 100, 100, this); // desenha na posição (50,50) com tamanho 100x100
	    }


	}
	
	// Criar/actualizar formas que serao usadas como obstacles
	private void updateObstacles() {
	    // Limpar a lista para não estar sempre a adicionar os retângulos sempre q o drawGraphics é chamado
	    obstacles.clear();

	    // Criação dos retângulos (Rectangle2D)
	    Rectangle2D rectBaixo1InicioMeio = new Rectangle2D.Double(200, getHeight() - 400, 150, 400);
	    Rectangle2D rectBaixo1Meio       = new Rectangle2D.Double(725, getHeight() - 500, 150, 400);
	    Rectangle2D rectComecoCima       = new Rectangle2D.Double(0, getHeight() - 400, 100, 300);
	    Rectangle2D rectMeio1Meio        = new Rectangle2D.Double(200, 200, 400, 50);
	    Rectangle2D rectMeio2Cima        = new Rectangle2D.Double(70, 90, 900, 20);
	   
	    
	    // Shape com área (elipse - rect para subtrair)
	    Shape s1 = new Ellipse2D.Double(getWidth() - 400, getHeight() - 300, 200, 100);
	    double xr = (getWidth() - 400 + 0.5 * 200) - 20.0;
	    double yr = (getHeight() - 300 + 0.5 * 100) - 20.0;
	    double wr = 40.0;
	    double hr = 40.0;
	    Shape s2 = new Rectangle.Double(xr, yr, wr, hr);

	    Area a2 = new Area(s1);
	    Area a3 = new Area(s2);
	    a2.subtract(a3);
	    
	    // Adicionar ao ArrayList todos as variaveis
	    obstacles.add(rectBaixo1InicioMeio);
	    obstacles.add(rectBaixo1Meio);
	    obstacles.add(rectComecoCima);
	    obstacles.add(rectMeio1Meio);
	    obstacles.add(rectMeio2Cima);

	    obstacles.add(a2);
	    
	    obstacles.add(Obstacle1());
	    
	    obstacles.add(TransformedObstacleEllipRect());
	    
	}

	// desenha todos os obstáculos e elementos estáticos do cenário
	private void drawScenario(Graphics2D g2) {
	    g2.setStroke(new BasicStroke(3)); // Definir espessura 3px
	    
	    // Desenho dos retângulos (percorrer obstacles e desenhar)
	    // NOTA: Alguns obstacles são rects, outros Areas; pintamos todos de forma uniforme
	    for (Shape s : obstacles) {
	        // Decidir cor/estilo dependendo do tipo (mantém o teu visual actual)
	        // Para reproduzir exactamente o teu visual: desenhamos rects darkGray e bordas a preto
	        g2.setColor(Color.darkGray);
	        g2.fill(s);
	        g2.setColor(Color.black);
	        g2.draw(s);
	    }
	    
	    //Rectangle com metal
	    if (metalTexture != null) {
	        Rectangle2D rectMetal = new Rectangle2D.Double((getWidth()-300)/2, 0, 300, 50);

	        // Define a textura com a imagem e uma âncora (área de repetição)
	        Rectangle2D anchor = new Rectangle2D.Double(0, 0, metalTexture.getWidth(), metalTexture.getHeight());
	        TexturePaint texture = new TexturePaint(metalTexture, anchor);

	        g2.setPaint(texture);
	        g2.fill(rectMetal);

	        g2.setColor(Color.black);
	        g2.setStroke(new BasicStroke(3));
	        g2.draw(rectMetal);
	    }
	    

	    // Rect esquerda cima (decorativo, semi-transparente)
	    g2.setColor(new Color(255, 255, 255, 128));
	    g2.fillRect(0, 90, 70, 20);
	    // Linha tracejada
	    float[] dashPattern = {10, 5}; // 10px linha, 5px espaço
	    g2.setColor(Color.black);
	    g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER, 10, dashPattern, 0));
	    g2.drawRect(0, 90, 70, 20);

	    // Seta inicial 
	    Shape a1 = new Arrow(20, getHeight() - 70, 50, 50);
	    GradientPaint gp = new GradientPaint(20, 0, Color.white, 80, 0, Color.red);
	    g2.setPaint(gp);
	    g2.fill(a1);
	    GradientPaint gp1 = new GradientPaint(20, 0, Color.red, 80, 0, Color.white);
	    g2.setStroke(new BasicStroke(3));
	    g2.setPaint(gp1);
	    g2.draw(a1);
	    
	    // === Guardar o estado atual do sistema de coordenadas ===
	    AffineTransform oldTransform = g2.getTransform();
	    // Guardar o estado atual (para restaurar depois)
	    Composite originalComposite = g2.getComposite();
	    
	    // === Aplicar transformações globais ===
	    g2.translate(getWidth()/2, getHeight()/2);
	    g2.rotate(Math.toRadians(45));
	    g2.scale(1.2, 1.2);     
	    
	    // === Desenhar algo sob esta transformação global ===
	    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
	    g2.setColor(Color.BLUE);
	    Rectangle2D rectTransformedSystem = new Rectangle(70, 15, 100, 60);   
	    g2.fill(rectTransformedSystem);
	    
	    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.CLEAR, 0.5f));
	    Rectangle2D rect1TransformedSystem = new Rectangle(-20, -130, 100, 60);   
	    g2.fill(rect1TransformedSystem);
	    
	    // Restaurar o estado original (AlphaComposite)
	    g2.setComposite(originalComposite);
	    
	    g2.setColor(Color.BLACK);
	    g2.draw(rectTransformedSystem);
	    
	    // Configuracoes do texto
	    Font font =new Font("Serif", Font.BOLD , 24);
	    g2.setFont(font);
	    
	    g2.setColor(Color.MAGENTA);
	    
	    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

	    g2.drawString("Transformação Global", 0, -10);

	    // Restaurar o sistema de coordenadas original
	    g2.setTransform(oldTransform);
	    
	    //Configuracoes de texto 2
	    //Configuração da fonte
	    Font fonteTitulo = new Font("Arial", Font.BOLD, 28);
	    g2.setFont(fonteTitulo);
	    g2.setColor(Color.BLACK);
	    String texto = "ELETRO MAZE GAME";

	    FontMetrics metrics = g2.getFontMetrics(fonteTitulo);	//Obtemos dimensões exatas da fonte

	    //Calcular largura e altura do texto 
	    int textWidth = metrics.stringWidth(texto);
	    int textHeight = metrics.getHeight();

	    //para centrar no X
	    int xTextGameName = (getWidth() - textWidth) / 2;
	    int yTextGameName = textHeight;

	    g2.drawString(texto, xTextGameName, yTextGameName);

	    
	    //Aplicação do Clipping
	    Shape clipped = ClippedObstacle(g2);
	    obstacles.add(clipped);
	    
	    if (!gameWon && trophyImage != null) {
	        g2.drawImage(trophyImage, (int)trophyBounds.getX(), (int)trophyBounds.getY(),
	                     (int)trophyBounds.getWidth(), (int)trophyBounds.getHeight(), this);
	    }

	    
	}
	
	private void drawObstacle2(Graphics2D g2) {

	    // Aqui aplicamos a transformação e desenhamos 
	    at.setToTranslation(600, getHeight() - 175); // <-----------
	    at.rotate(Math.toRadians(angle));

	    Area Vent1 = new Area(rectVent1);
	    Vent1.add(new Area(rectVent2));
	    
	    Shape transformedVent1 = at.createTransformedShape(Vent1);
	    
	    g2.setColor(Color.darkGray);
	    g2.fill(transformedVent1);

	    g2.setColor(Color.black);
	    g2.draw(transformedVent1);
	    
	    obstacles.add(transformedVent1);

	}

	// desenha a ventoinha (aplica transformações e desenha)
	private void drawFan(Graphics2D g2) {

	    // Ventoinha base (só a forma base; a transformação/rotação é feita em drawFan)
	    rectVent1 = new Rectangle2D.Double(-100, -10, 200, 20);
	    rectVent2 = new Rectangle2D.Double(-10, -100, 20, 200);
		
	    // Aqui aplicamos a transformação e desenhamos 
	    at.setToTranslation(600, getHeight() - 175); // <-----------
	    at.rotate(Math.toRadians(angle));

	    Area Vent1 = new Area(rectVent1);
	    Vent1.add(new Area(rectVent2));
	    
	    Shape transformedVent1 = at.createTransformedShape(Vent1);
	    
	    g2.setColor(Color.darkGray);
	    g2.fill(transformedVent1);

	    g2.setColor(Color.black);
	    g2.draw(transformedVent1);
	    
	    obstacles.add(transformedVent1);

	}
	
	private Shape Obstacle1() {
	    //Criar forma complexa
	    GeneralPath p = new GeneralPath(GeneralPath.WIND_EVEN_ODD);
	    p.moveTo(-50f, -50f);
	    p.quadTo(-85f, 0f, -50f, 50f);
	    p.lineTo(50f, 50f);
	    p.curveTo(10f, 25f, 90f, -25f, 50f, -50f);
	    p.closePath();
	    
	    // Criar translacao para o sítio certo no ecrã
	    AffineTransform tr = new AffineTransform();
	    tr.translate(1100, getHeight() - 450);
	    
	    //Aplicar translacao no objeto e guarda-la novamnte na variavel
	    Shape obstaculo1 = tr.createTransformedShape(p);
	    
	    return (obstaculo1);
	}
	
	private Shape TransformedObstacleEllipRect() {
		// ===== Nova ventoinha composta (elipse + pá) =====

		// Elipse central
		Ellipse2D elipseCentro = new Ellipse2D.Double(-30, -30, 60, 60);

		// Pá (rectângulo vertical)
		Rectangle2D rectObstaculo = new Rectangle2D.Double(-10, -100, 20, 100);

		// Combinar as duas formas numa só (usando Area)
		Area ObstacleEllipRect = new Area(elipseCentro);
		ObstacleEllipRect.add(new Area(rectObstaculo));

		// Transladar para a posição desejada no ecrã
		AffineTransform tr = new AffineTransform();
		tr.translate(1250, getHeight() - 200 + ObsY); // posição da ventoinha
		
		Shape TransformedObstacleEllipRect = tr.createTransformedShape(ObstacleEllipRect);
		
		return TransformedObstacleEllipRect;
	}
	
	private Shape ClippedObstacle(Graphics2D g2) {
	    // === Guardar o clip atual ===
	    Shape oldClip = g2.getClip();
	    
	    int ElliCordsX = 1000 ;

	    // === Definir um novo clipping ===
	    Ellipse2D clipArea = new Ellipse2D.Double(ElliCordsX, getHeight() - 200, 150, 150);
	    g2.setColor(new Color(0, 0, 0, 100));
	    g2.draw(clipArea);
	    g2.setClip(clipArea);

	    //Desenhar algo dentro desse clipping
	    Rectangle2D rectInsideClip = new Rectangle2D.Double(ElliCordsX + 10, getHeight() - 185, 125, 70);
	    g2.setColor(new Color(0, 0, 255, 100));
	    g2.fill(rectInsideClip);
	    g2.setColor(Color.black);
	    g2.draw(rectInsideClip);
	    

	    // === Restaurar o clip original
	    g2.setClip(oldClip);

	    // === Return a área total para colisões ===
	    Area clippedShape = new Area(clipArea);
	    clippedShape.intersect(new Area(rectInsideClip));

	    return (clippedShape);
	}
	
	//Metodo para inverter as cores de uma imagem utilizando WritableRaster
	private BufferedImage inverterCores(BufferedImage img) {
	    int largura = img.getWidth();
	    int altura = img.getHeight();

	    // Criar nova imagem com o mesmo tipo
	    BufferedImage imagemEditada = new BufferedImage(largura, altura, img.getType());

	    WritableRaster origem = img.getRaster();
	    WritableRaster destino = imagemEditada.getRaster();

	    int[] pixel = new int[4]; // valores RGB

	    
	    //passar por cada pixel
	    for (int y = 0; y < altura; y++) {
	        for (int x = 0; x < largura; x++) {
	            origem.getPixel(x, y, pixel);//Ir buscar o pixel da imagem

	            // Inverter cores
	            pixel[0] = 255 - pixel[0];
	            pixel[1] = 255 - pixel[1];
	            pixel[2] = 255 - pixel[2];

	            destino.setPixel(x, y, pixel);//Guardar o pixel invertido na nova imagem
	        }
	    }

	    return imagemEditada;
	}
	
	private void drawModifiedImage(Graphics2D g2) {
	    if (imgModificada1 != null) {
	        g2.drawImage(imgModificada1, 250, 400, 50, 50, this);
	    }
	}

	
	
	private BufferedImage brightenImage(BufferedImage img) {
	    RescaleOp op = new RescaleOp(2f, 50, null); // brilho e intensidade)
	    return op.filter(img, null);
	}
	
	private void drawModifiedImage1(Graphics2D g2) {
	    if (imgModificada1 != null) {
	        g2.drawImage(imgModificadaPapagaio1, 250, 250, 50, 50, this);
	    }
	}
	
	private BufferedImage applyConvolve(int s, float[] data, BufferedImage imgIn) {
	    // Se a imagem for indexed, converte para ARGB primeiro
	    if (imgIn.getType() == BufferedImage.TYPE_BYTE_INDEXED) {
	        imgIn = convertToARGB(imgIn);
	    }

	    // Criação do kernel de convolução
	    Kernel ker = new Kernel(s, s, data);

	    // Criação do filtro de convolução
	    ConvolveOp op = new ConvolveOp(ker);

	    // Aplica o filtro e devolve a imagem resultante
	    return op.filter(imgIn, null);
	}
	
	// Smooth
	private BufferedImage smoothImage(BufferedImage img) {
	    float[] data = {
	        1/9f, 1/9f, 1/9f,
	        1/9f, 1/9f, 1/9f,
	        1/9f, 1/9f, 1/9f
	    };
	    return applyConvolve(3, data, img);
	}

	private void drawModifiedImage2(Graphics2D g2) {
	    if (imgModificada1 != null) {
	        g2.drawImage(imgModificadaPapagaio2, 250, 325, 50, 50, this);
	    }
	}
	
	//Colocar a preto e branco
	private BufferedImage toGrayScale(BufferedImage imgIn) {
	    // Se a imagem for indexed converte para ARGB primeiro
	    if (imgIn.getType() == BufferedImage.TYPE_BYTE_INDEXED) {
	        imgIn = convertToARGB(imgIn);
	    }

	    // Cria uma nova imagem ARGB
	    BufferedImage imgOut = new BufferedImage(imgIn.getWidth(), imgIn.getHeight(), BufferedImage.TYPE_INT_ARGB);

	    WritableRaster rasterIn = imgIn.getRaster();
	    WritableRaster rasterOut = imgOut.getRaster();

	    int[] rgba = new int[4];

	    // Percorrer todos os pixels
	    for (int x = 0; x < imgIn.getWidth(); x++) {
	        for (int y = 0; y < imgIn.getHeight(); y++) {
	            rasterIn.getPixel(x, y, rgba);       // Lê pixel
	            int gray = (int)((rgba[0] + rgba[1] + rgba[2]) / 3f);  // Média RGB
	            rgba[0] = rgba[1] = rgba[2] = gray;  // Substitui por cinza
	            rasterOut.setPixel(x, y, rgba);      // Grava na imagem de saída
	        }
	    }

	    return imgOut;
	}


	private void drawModifiedImage3(Graphics2D g2) {
	    if (imgModificada1 != null) {
	        g2.drawImage(imgModificadaPapagaio3, 250, 475, 50, 50, this);
	    }
	}
	
	//Criacao de metodo para converter as imagens
	private BufferedImage convertToARGB(BufferedImage img) {
	    // Cria uma nova imagem do tipo ARGB
	    BufferedImage imgARGB = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
	    Graphics2D g = imgARGB.createGraphics();
	    g.drawImage(img, 0, 0, null); // copia os pixels da original
	    g.dispose();
	    return imgARGB;
	}

	
	
	// desenha o player e actualiza os bounds
	private void drawPlayer(Graphics2D g2) {
	    at1.setToTranslation(playerX, playerY);
	    at1.scale(0.07, 0.07);
	    if (player != null) {
	        g2.drawImage(player, at1, this);
	    }

	    // Bounds do player
	    playerBounds = new Rectangle2D.Double(playerX, playerY, player.getWidth() * 0.07,
	            player.getHeight() * 0.07);

	    // Para ver o bounds do player
	    g2.setColor(Color.green); g2.draw(playerBounds);
	}


	private void scenarioUpdate() {
		angle = (angle + 2) % 360; // para limitar o angle sempre q chega a 360 fica 0
		
	    //atualizar movimento do TransformedObstacleEllipRect
	    if (fanMovingDown) {
	    	ObsY += ObsSpeed;
	        if (ObsY > 150) {
	            fanMovingDown = false;
	        }
	    } else {
	        ObsY -= ObsSpeed;
	        if (ObsY < -50) {
	            fanMovingDown = true;
	        }
	    }
	    
	    if (!selectedB1) {
	        boolean moved = false;

	        if (upPressed) { playerY -= speed; moved = true; }
	        if (downPressed) { playerY += speed; moved = true; }
	        if (leftPressed) { playerX -= speed; moved = true; }
	        if (rightPressed) { playerX += speed; moved = true; }

	        if (moved && playerBounds != null) {
	            playerBounds.setFrame(playerX, playerY, player.getWidth() * 0.07, player.getHeight() * 0.07);
	        }
	    }

		// metodo para caso bata em alguma coisa do ecra o player voltar ao inicio
		if (checkCollision()) {
			System.out.println("Colidiste com algum obstáculo !");
			resetPlayer();
		}

		// metodo para caso passe as margens do ecra o player voltar ao inicio
		if (playerBounds != null) {
			if (playerBounds.getMinX() < 0 || playerBounds.getMaxX() > getWidth() || playerBounds.getMinY() < 0
					|| playerBounds.getMaxY() > getHeight()) {

				System.out.println("Saiste fora do ecrã !");
				resetPlayer();
			}
		}
		
		if (!gameWon && playerBounds != null && trophyBounds.intersects(playerBounds)) {
		    gameWon = true;
		    System.out.println("Ganhaste o jogo!");
		    javax.swing.JOptionPane.showMessageDialog(this, "Ganhaste o jogo!");
		    
		    // Executar a reinicialização no EDT, depois da caixa de diálogo fechar
		    SwingUtilities.invokeLater(() -> {
		        // Voltar o player à posição inicial
		        playerX = 100;
		        playerY = getHeight() - 65;

		        // Tornar o troféu visível novamente
		        gameWon = false;

		        // Atualizar bounds do player
		        if (playerBounds != null) {
		            playerBounds.setFrame(playerX, playerY, player.getWidth() * 0.07, player.getHeight() * 0.07);
		        }

		        // Redesenhar o painel
		        repaint();
		    });
		}
		
		
		
	}

	void resetPlayer() {
		playerX = 100;
		playerY = getHeight() - 65;
		selectedB1 = false;
		repaint();
	}

	private boolean checkCollision() {
		if (playerBounds == null)
			return false;

		// Cópia local para evitar modificações durante a iteração
		ArrayList<Shape> currentObstacles = new ArrayList<>(obstacles);

		for (Shape s : currentObstacles) {
			if (s.intersects(playerBounds.getBounds2D())) {
				Area areaPlayer = new Area(playerBounds);
				Area areaObstacle = new Area(s);
				areaPlayer.intersect(areaObstacle);
				if (!areaPlayer.isEmpty()) {
					return true;
				}
			}
		}
		return false;
	}
	
	public void printGame() {
	    if (pj.printDialog()) {  // Mostra a caixa de diálogo da impressora
	        try {
	            pj.print();        // Inicia o processo de impressão
	        } catch (PrinterException ex) {
	            ex.printStackTrace();
	        }
	    }
	}


	@Override
	public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
	    if (pageIndex > 0) return NO_SUCH_PAGE;

	    // Cria uma cópia do Graphics para não interferir com o jogo
	    Graphics2D g2 = (Graphics2D) graphics.create();

	    // Ajustar escala à folha
	    double scaleX = pageFormat.getImageableWidth() / getWidth();
	    double scaleY = pageFormat.getImageableHeight() / getHeight();
	    double scale = Math.min(scaleX, scaleY);
	    g2.scale(scale, scale);

	    // Fazer cópias temporárias dos dados principais (não mexe nos originais)
	    ArrayList<Shape> obstaclesBackup = new ArrayList<>(obstacles);
	    Rectangle2D playerBoundsBackup = (playerBounds != null) ? 
	                                     (Rectangle2D) playerBounds.clone() : null;
	    double tempPlayerX = playerX;
	    double tempPlayerY = playerY;

	    // Chamar o método que desenha o jogo (sem alterar o real)
	    drawGraphics(g2);

	    // Restaurar dados (garantia extra, embora as cópias já protejam)
	    obstacles = obstaclesBackup;
	    playerBounds = playerBoundsBackup;
	    playerX = tempPlayerX;
	    playerY = tempPlayerY;

	    // Libertar o Graphics criado
	    g2.dispose();

	    return PAGE_EXISTS;
	}



	@Override
	public void keyTyped(KeyEvent e) {
		// TODO Auto-generated method stub

	}

	@Override
	public void keyPressed(KeyEvent e) {
	    switch (e.getKeyCode()) {
	        case KeyEvent.VK_W, KeyEvent.VK_UP -> upPressed = true;
	        case KeyEvent.VK_S, KeyEvent.VK_DOWN -> downPressed = true;
	        case KeyEvent.VK_A, KeyEvent.VK_LEFT -> leftPressed = true;
	        case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> rightPressed = true;
	    }
	}

	@Override
	public void keyReleased(KeyEvent e) {
	    switch (e.getKeyCode()) {
	        case KeyEvent.VK_W, KeyEvent.VK_UP -> upPressed = false;
	        case KeyEvent.VK_S, KeyEvent.VK_DOWN -> downPressed = false;
	        case KeyEvent.VK_A, KeyEvent.VK_LEFT -> leftPressed = false;
	        case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> rightPressed = false;
	    }
	}


	@Override
	public void mouseDragged(MouseEvent e) {
		if (selectedB1) { // se o player estiver selecionado
			// calcular o movimento do rato
			int dx = e.getX() - firstX;
			int dy = e.getY() - firstY;

			// atualizar a posicao do player
			playerX += dx;
			playerY += dy;

			// atualizar as coordenadas
			firstX = e.getX();
			firstY = e.getY();

			// atualizra os bounds
			playerBounds.setFrame(playerX, playerY, player.getWidth() * 0.08, player.getHeight() * 0.08);

			// Repaint ao painel
			repaint();
		}
	}

	@Override
	public void mouseMoved(MouseEvent e) {
		// TODO Auto-generated method stub

	}

	@Override
	public void mouseClicked(MouseEvent e) {

	}

	@Override
	public void mousePressed(MouseEvent e) {
		if (e.getButton() == MouseEvent.BUTTON1) {
			if (playerBounds != null && playerBounds.contains(e.getPoint())) {
				selectedB1 = true;
				firstX = e.getX();
				firstY = e.getY();
			} else {
				selectedB1 = false;
			}
		}

	}

	@Override
	public void mouseReleased(MouseEvent e) {
		selectedB1 = false;
	}

	@Override
	public void mouseEntered(MouseEvent e) {
		// TODO Auto-generated method stub

	}

	@Override
	public void mouseExited(MouseEvent e) {
		// TODO Auto-generated method stub

	}

}
