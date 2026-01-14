//VideoStream

import java.io.*;

public class VideoStream {

  FileInputStream fis; //arquivo de video
  int frame_nb; //num do frame atual

  //-----------------------------------
  //construtor
  //-----------------------------------
  public VideoStream(String filename) throws Exception{

    //inicializa variaveis
    fis = new FileInputStream(filename);
    frame_nb = 0;
  }

  //-----------------------------------
  // getnextframe
  //retorna o proximo frame como um array de bytes e o tamanho do frame
  //-----------------------------------
  public int getnextframe(byte[] frame) throws Exception
  {
    int length = 0;
    String length_string;
    byte[] frame_length = new byte[5];

    //le o tamanho do frame atual
    fis.read(frame_length,0,5);
	
    //transforma frame_length pra inteiro
    length_string = new String(frame_length);
    length = Integer.parseInt(length_string);
	
    return(fis.read(frame,0,length));
  }
} 