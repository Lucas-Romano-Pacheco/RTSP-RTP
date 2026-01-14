/* ------------------
   Server
   uso: java Server [porta]
   ---------------------- */


import java.io.*;
import java.net.*;
import java.awt.*;
import java.util.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.Timer;

public class Server extends JFrame implements ActionListener {

  //coisas RTP
  DatagramSocket RTPsocket; //socket UDP
  DatagramPacket senddp; //pacote com frames

  InetAddress ClientIPAddr; //ip do cliente
  int RTP_dest_port = 0; //porta destino (do cliente)

  //interface
  JLabel label;

  //coisas do video
  int imagenb = 0; //num da imagem atual
  VideoStream video; //objeto pro video
  static int MJPEG_TYPE = 26; //tipo mjpeg
  static int FRAME_PERIOD = 100; //100ms entre frames
  static int VIDEO_LENGTH = 500; //comprimento do video

  Timer timer; //timer pros frames
  byte[] buf; //buffer das imagens

  //coisas RTSP
  //estados
  final static int INIT = 0;
  final static int READY = 1;
  final static int PLAYING = 2;
  //tipos de msg
  final static int SETUP = 3;
  final static int PLAY = 4;
  final static int PAUSE = 5;
  final static int TEARDOWN = 6;

  static int state; //estado atual
  Socket RTSPsocket; //socket RTSP
  //streams
  static BufferedReader RTSPBufferedReader;
  static BufferedWriter RTSPBufferedWriter;
  static String VideoFileName; //arquivo pedido
  static int RTSP_ID = 123456; //ID da sessao
  int RTSPSeqNb = 0; //num de sequencia
  
  final static String CRLF = "\r\n";

  //--------------------------------
  //Construtor
  //--------------------------------
  public Server(){

    //init Frame
    super("Server");

    //init Timer
    timer = new Timer(FRAME_PERIOD, this);
    timer.setInitialDelay(0);
    timer.setCoalesce(true);

    //buffer
    buf = new byte[15000]; 

    //fecha janela
    addWindowListener(new WindowAdapter() {
      public void windowClosing(WindowEvent e) {
	//para timer e sai
	timer.stop();
	System.exit(0);
      }});

    //gui
    label = new JLabel("Send frame #        ", JLabel.CENTER);
    getContentPane().add(label, BorderLayout.CENTER);
  }
          
  //------------------------------------
  //main
  //------------------------------------
  public static void main(String argv[]) throws Exception
  {
    //cria server
    Server theServer = new Server();

    //mostra gui
    theServer.pack();
    theServer.setVisible(true);

    //pega porta
    int RTSPport = Integer.parseInt(argv[0]);
   
    //conexao tcp pro cliente
    ServerSocket listenSocket = new ServerSocket(RTSPport);
    theServer.RTSPsocket = listenSocket.accept();
    listenSocket.close();

    //pega ip
    theServer.ClientIPAddr = theServer.RTSPsocket.getInetAddress();

    //comeca no INIT
    state = INIT;

    //streams
    RTSPBufferedReader = new BufferedReader(new InputStreamReader(theServer.RTSPsocket.getInputStream()) );
    RTSPBufferedWriter = new BufferedWriter(new OutputStreamWriter(theServer.RTSPsocket.getOutputStream()) );

    //espera SETUP
    int request_type;
    boolean done = false;
    while(!done)
      {
	request_type = theServer.parse_RTSP_request(); //blocante
	
	if (request_type == SETUP)
	  {
	    done = true;

	    //muda estado
	    state = READY;
	    System.out.println("New RTSP state: READY");
   
	    //responde
	    theServer.send_RTSP_response();
   
	    //init video
	    theServer.video = new VideoStream(VideoFileName);

	    //init socket rtp
	    theServer.RTPsocket = new DatagramSocket();
	  }
      }

     //loop pras requisicoes
    while(true)
      {
	//le requisicao
	request_type = theServer.parse_RTSP_request(); //blocante
	    
	if ((request_type == PLAY) && (state == READY))
	  {
	    //responde
	    theServer.send_RTSP_response();
	    //comeca timer
	    theServer.timer.start();
	    //muda estado
	    state = PLAYING;
	    System.out.println("New RTSP state: PLAYING");
	  }
	else if ((request_type == PAUSE) && (state == PLAYING))
	  {
	    //responde
	    theServer.send_RTSP_response();
	    //para timer
	    theServer.timer.stop();
	    //muda estado
	    state = READY;
	    System.out.println("New RTSP state: READY");
	  }
	else if (request_type == TEARDOWN)
	  {
	    //responde
	    theServer.send_RTSP_response();
	    //para timer
	    theServer.timer.stop();
	    //fecha sockets
	    theServer.RTSPsocket.close();
	    theServer.RTPsocket.close();

	    System.exit(0);
	  }
      }
  }


  //------------------------
  //Handler do timer
  //------------------------
  public void actionPerformed(ActionEvent e) {

    //se nao acabou o video
    if (imagenb < VIDEO_LENGTH)
      {
	//prox imagem
	imagenb++;
       
	try {
	  //pega proximo frame
	  int image_length = video.getnextframe(buf);

	  //cria pacote RTP
	  RTPpacket rtp_packet = new RTPpacket(MJPEG_TYPE, imagenb, imagenb*FRAME_PERIOD, buf, image_length);
	  
	  //tamanho do pacote
	  int packet_length = rtp_packet.getlength();

	  //pega bytes do pacote
	  byte[] packet_bits = new byte[packet_length];
	  rtp_packet.getpacket(packet_bits);

	  //manda pacote UDP
	  senddp = new DatagramPacket(packet_bits, packet_length, ClientIPAddr, RTP_dest_port);
	  RTPsocket.send(senddp);

	  //System.out.println("Send frame #"+imagenb);
	  //mostra header
	  rtp_packet.printheader();

	  //atualiza gui
	  label.setText("Send frame #" + imagenb);
	}
	catch(Exception ex)
	  {
	    System.out.println("Exception caught: "+ex);
	    System.exit(0);
	  }
      }
    else
      {
	//fim do video
	timer.stop();
      }
  }

  //------------------------------------
  //Le requisicao RTSP
  //------------------------------------
  private int parse_RTSP_request()
  {
    int request_type = -1;
    try{
      //le linha da req
      String RequestLine = RTSPBufferedReader.readLine();
      //System.out.println("RTSP Server - Received from Client:");
      System.out.println(RequestLine);

      StringTokenizer tokens = new StringTokenizer(RequestLine);
      String request_type_string = tokens.nextToken();

      //ve qual tipo
      if ((new String(request_type_string)).compareTo("SETUP") == 0)
	request_type = SETUP;
      else if ((new String(request_type_string)).compareTo("PLAY") == 0)
	request_type = PLAY;
      else if ((new String(request_type_string)).compareTo("PAUSE") == 0)
	request_type = PAUSE;
      else if ((new String(request_type_string)).compareTo("TEARDOWN") == 0)
	request_type = TEARDOWN;

      if (request_type == SETUP)
	{
	  //pega arquivo
	  VideoFileName = tokens.nextToken();
	}

      //le CSeq
      String SeqNumLine = RTSPBufferedReader.readLine();
      System.out.println(SeqNumLine);
      tokens = new StringTokenizer(SeqNumLine);
      tokens.nextToken();
      RTSPSeqNb = Integer.parseInt(tokens.nextToken());
	
      //ultima linha
      String LastLine = RTSPBufferedReader.readLine();
      System.out.println(LastLine);

      if (request_type == SETUP)
	{
	  //pega porta
	  tokens = new StringTokenizer(LastLine);
	  for (int i=0; i<3; i++)
	    tokens.nextToken(); //pula coisas
	  RTP_dest_port = Integer.parseInt(tokens.nextToken());
	}
      //se nao, eh Session
    }
    catch(Exception ex)
      {
	System.out.println("Exception caught: "+ex);
	System.exit(0);
      }
    return(request_type);
  }

  //------------------------------------
  //Manda resposta RTSP
  //------------------------------------
  private void send_RTSP_response()
  {
    try{
      RTSPBufferedWriter.write("RTSP/1.0 200 OK"+CRLF);
      RTSPBufferedWriter.write("CSeq: "+RTSPSeqNb+CRLF);
      RTSPBufferedWriter.write("Session: "+RTSP_ID+CRLF);
      RTSPBufferedWriter.flush();
      //System.out.println("RTSP Server - Sent response to Client.");
    }
    catch(Exception ex)
      {
	System.out.println("Exception caught: "+ex);
	System.exit(0);
      }
  }
} 