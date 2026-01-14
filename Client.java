import java.io.*;
import java.net.*;
import java.util.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.Timer;

public class Client{

  //parte grafica
  JFrame f = new JFrame("Client");
  JButton setupButton = new JButton("Setup");
  JButton playButton = new JButton("Play");
  JButton pauseButton = new JButton("Pause");
  JButton tearButton = new JButton("Teardown");
  JPanel mainPanel = new JPanel();
  JPanel buttonPanel = new JPanel();
  JLabel iconLabel = new JLabel();
  ImageIcon icon;


  //coisas do RTP
  DatagramPacket rcvdp; //pacote do server
  DatagramSocket RTPsocket; //socket pros pacotes
  static int RTP_RCV_PORT = 25000; //porta
  
  Timer timer; //timer pro socket
  byte[] buf; //buffer de dados 
 
  //coisas do RTSP
  //estados 
  final static int INIT = 0;
  final static int READY = 1;
  final static int PLAYING = 2;
  static int state; //estado atual
  Socket RTSPsocket; //socket rtsp
  //streams
  static BufferedReader RTSPBufferedReader;
  static BufferedWriter RTSPBufferedWriter;
  static String VideoFileName; //nome do arquivo
  int RTSPSeqNb = 0; //num de sequencia
  int RTSPid = 0; //ID da sessao

  final static String CRLF = "\r\n";

  //constantes
  static int MJPEG_TYPE = 26; //tipo MJPEG
 

  public Client() {

    //constroi a janela
 
    //Frame
    f.addWindowListener(new WindowAdapter() {
       public void windowClosing(WindowEvent e) {
	 System.exit(0);
       }
    });

    //Botoes
    buttonPanel.setLayout(new GridLayout(1,0));
    buttonPanel.add(setupButton);
    buttonPanel.add(playButton);
    buttonPanel.add(pauseButton);
    buttonPanel.add(tearButton);
    setupButton.addActionListener(new setupButtonListener());
    playButton.addActionListener(new playButtonListener());
    pauseButton.addActionListener(new pauseButtonListener());
    tearButton.addActionListener(new tearButtonListener());

    //Label pra imagem
    iconLabel.setIcon(null);
    
    //layout
    mainPanel.setLayout(null);
    mainPanel.add(iconLabel);
    mainPanel.add(buttonPanel);
    iconLabel.setBounds(0,0,380,280);
    buttonPanel.setBounds(0,280,380,50);

    f.getContentPane().add(mainPanel, BorderLayout.CENTER);
    f.setSize(new Dimension(390,370));
    f.setVisible(true);

    //timer
    timer = new Timer(20, new timerListener());
    timer.setInitialDelay(0);
    timer.setCoalesce(true);

    //aloca buffer
    buf = new byte[15000];    
  }

  //------------------------------------
  //main
  //------------------------------------
  public static void main(String argv[]) throws Exception
  {
    //Cria cliente
    Client theClient = new Client();
    
    //pega dados do terminal
    int RTSP_server_port = Integer.parseInt(argv[1]);
    String ServerHost = argv[0];
    InetAddress ServerIPAddr = InetAddress.getByName(ServerHost);

    //nome do arquivo
    VideoFileName = argv[2];

    //conecta no server
    theClient.RTSPsocket = new Socket(ServerIPAddr, RTSP_server_port);

    //streams
    RTSPBufferedReader = new BufferedReader(new InputStreamReader(theClient.RTSPsocket.getInputStream()) );
    RTSPBufferedWriter = new BufferedWriter(new OutputStreamWriter(theClient.RTSPsocket.getOutputStream()) );

    //comeca no INIT
    state = INIT;
  }


  //------------------------------------
  //Handlers dos botoes
  //------------------------------------

  //botao Setup
  class setupButtonListener implements ActionListener{
    public void actionPerformed(ActionEvent e){

      //System.out.println("Setup Button pressed !");      

      if (state == INIT) 
	{
	  //socket RTP
	  try{
	    //novo socket
	    RTPsocket = new DatagramSocket(RTP_RCV_PORT);

	    //timeout
	    RTPsocket.setSoTimeout(5);

	  }
	  catch (SocketException se)
	    {
	      System.out.println("Socket exception: "+se);
	      System.exit(0);
	    }

	  //seq inicial
	  RTSPSeqNb = 1;
	 
	  //manda SETUP
	  send_RTSP_request("SETUP");

	  //espera resposta 
	  if (parse_server_response() != 200)
	    System.out.println("Invalid Server Response");
	  else 
	    {
	      //muda estado 
	      state = READY;
	      System.out.println("New RTSP state: READY");
	    }
	}
    }
  }
  
  //botao Play
  class playButtonListener implements ActionListener {
    public void actionPerformed(ActionEvent e){

      //System.out.println("Play Button pressed !"); 

      if (state == READY) 
	{
	  //+1 no seq
	  RTSPSeqNb++;

	  //manda PLAY
	  send_RTSP_request("PLAY");

	  //espera resposta
	  if (parse_server_response() != 200)
		  System.out.println("Invalid Server Response");
	  else 
	    {
	      //muda estado
	      state = PLAYING;
	      System.out.println("New RTSP state: PLAYING");

	      //comeca timer
	      timer.start();
	    }
	}
    }
  }


  //botao Pause
  class pauseButtonListener implements ActionListener {
    public void actionPerformed(ActionEvent e){

      //System.out.println("Pause Button pressed !");   

      if (state == PLAYING) 
	{
	  //+1 no seq
	  RTSPSeqNb++;

	  //manda PAUSE
	  send_RTSP_request("PAUSE");
	
	  //espera resposta
	 if (parse_server_response() != 200)
		  System.out.println("Invalid Server Response");
	  else 
	    {
	      //muda estado
	      state = READY;
	      System.out.println("New RTSP state: READY");
	      
	      //para timer
	      timer.stop();
	    }
	}
    }
  }

  //botao Teardown
  class tearButtonListener implements ActionListener {
    public void actionPerformed(ActionEvent e){

      //System.out.println("Teardown Button pressed !");  

      //+1 no seq
      RTSPSeqNb++;
      
      //manda TEARDOWN
      send_RTSP_request("TEARDOWN");

      //espera resposta
      if (parse_server_response() != 200)
	System.out.println("Invalid Server Response");
      else 
	{     
	  //muda estado
	  state = INIT;
	  System.out.println("New RTSP state: INIT");

	  //para timer
	  timer.stop();

	  //sai
	  System.exit(0);
	}
    }
  }


  //------------------------------------
  //Handler do timer
  //------------------------------------
  
  class timerListener implements ActionListener {
    public void actionPerformed(ActionEvent e) {
      
      //pacote novo
      rcvdp = new DatagramPacket(buf, buf.length);

      try{
	//recebe pacote
	RTPsocket.receive(rcvdp);
	  
	//cria objeto RTP
	RTPpacket rtp_packet = new RTPpacket(rcvdp.getData(), rcvdp.getLength());

	//mostra info 
	System.out.println("Got RTP packet with SeqNum # "+rtp_packet.getsequencenumber()+" TimeStamp "+rtp_packet.gettimestamp()+" ms, of type "+rtp_packet.getpayloadtype());
	
	//mostra header
	rtp_packet.printheader();

	//pega payload
	int payload_length = rtp_packet.getpayload_length();
	byte [] payload = new byte[payload_length];
	rtp_packet.getpayload(payload);

	//cria imagem
	Toolkit toolkit = Toolkit.getDefaultToolkit();
	Image image = toolkit.createImage(payload, 0, payload_length);
	
	//mostra imagem
	icon = new ImageIcon(image);
	iconLabel.setIcon(icon);
      }
      catch (InterruptedIOException iioe){
	//System.out.println("Nothing to read");
      }
      catch (IOException ioe) {
	System.out.println("Exception caught: "+ioe);
      }
    }
  }

  //------------------------------------
  //Le resposta do Server
  //------------------------------------
  private int parse_server_response() 
  {
    int reply_code = 0;

    try{
      //pega codigo
      String StatusLine = RTSPBufferedReader.readLine();
      //System.out.println("RTSP Client - Received from Server:");
      System.out.println(StatusLine);
    
      StringTokenizer tokens = new StringTokenizer(StatusLine);
      tokens.nextToken(); //pula versao
      reply_code = Integer.parseInt(tokens.nextToken());
      
      //se ok, le mais 2 linhas
      if (reply_code == 200)
	{
	  String SeqNumLine = RTSPBufferedReader.readLine();
	  System.out.println(SeqNumLine);
	  
	  String SessionLine = RTSPBufferedReader.readLine();
	  System.out.println(SessionLine);
	
	  //se INIT, pega ID
	  tokens = new StringTokenizer(SessionLine);
	  tokens.nextToken(); //pula "Session:"
	  RTSPid = Integer.parseInt(tokens.nextToken());
	}
    }
    catch(Exception ex)
      {
	System.out.println("Exception caught: "+ex);
	System.exit(0);
      }
    
    return(reply_code);
  }

  //------------------------------------
  //Manda mensagem RTSP
  //------------------------------------
  private void send_RTSP_request(String request_type)
  {
    try{
      //escreve no socket

      //linha requisicao
      RTSPBufferedWriter.write(request_type + " " + VideoFileName + " RTSP/1.0" + CRLF);

      //linha CSeq
      RTSPBufferedWriter.write("CSeq: " + RTSPSeqNb + CRLF);

      //se SETUP, linha Transport, se não, linha Session
      if (request_type.equals("SETUP")) {
        RTSPBufferedWriter.write("Transport: RTP/UDP; client_port= " + RTP_RCV_PORT + CRLF);
      }
      else {
        RTSPBufferedWriter.write("Session: " + RTSPid + CRLF);
      }

      RTSPBufferedWriter.flush();
    }
    catch(Exception ex)
      {
	System.out.println("Exception caught: "+ex);
	System.exit(0);
      }
  }

}//fim do Client 