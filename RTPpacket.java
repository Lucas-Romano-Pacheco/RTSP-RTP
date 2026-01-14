//classe RTPpacket

public class RTPpacket{

  //tamanho header
  static int HEADER_SIZE = 12;

  //campos do header
  public int Version;
  public int Padding;
  public int Extension;
  public int CC;
  public int Marker;
  public int PayloadType;
  public int SequenceNumber;
  public int TimeStamp;
  public int Ssrc;
  
  //os bytes do header
  public byte[] header;

  //tamanho payload
  public int payload_size;
  //os bytes do payload
  public byte[] payload;
  


  //--------------------------
  //construtor pra criar pacote
  //--------------------------
  public RTPpacket(int PType, int Framenb, int Time, byte[] data, int data_length){
    //default
    Version = 2;
    Padding = 0;
    Extension = 0;
    CC = 0;
    Marker = 0;
    Ssrc = 0;

    //campos q mudam
    SequenceNumber = Framenb;
    TimeStamp = Time;
    PayloadType = PType;
    
    //cria header
    header = new byte[HEADER_SIZE];

    // preenche header
    
    // byte 0: Version(2 bits), Padding(1 bit), Extension(1 bit), CC(4 bits)
    header[0] = (byte)(Version << 6 | Padding << 5 | Extension << 4 | CC);
    
    // byte 1: Marker(1 bit), PayloadType(7 bits)
    header[1] = (byte)(Marker << 7 | PayloadType & 0x7F);
    
    // bytes 2-3: Sequence number (16 bits)
    header[2] = (byte)(SequenceNumber >> 8);
    header[3] = (byte)(SequenceNumber & 0xFF);
    
    // bytes 4-7: Timestamp (32 bits)
    header[4] = (byte)(TimeStamp >> 24);
    header[5] = (byte)(TimeStamp >> 16);
    header[6] = (byte)(TimeStamp >> 8);
    header[7] = (byte)(TimeStamp & 0xFF);
    
    // bytes 8-11: SSRC (32 bits)
    header[8] = (byte)(Ssrc >> 24);
    header[9] = (byte)(Ssrc >> 16);
    header[10] = (byte)(Ssrc >> 8);
    header[11] = (byte)(Ssrc & 0xFF);

    //cria payload
    payload_size = data_length;
    payload = new byte[data_length];

    //copia dados pro payload
    for (int i=0; i < data_length; i++)
      payload[i] = data[i];
  }
    
  //--------------------------
  //construtor pra ler pacote
  //--------------------------
  public RTPpacket(byte[] packet, int packet_size)
  {
    //default
    Version = 2;
    Padding = 0;
    Extension = 0;
    CC = 0;
    Marker = 0;
    Ssrc = 0;

    //ve se pacote tem tamanho ok
    if (packet_size >= HEADER_SIZE) 
      {
	//pega header
	header = new byte[HEADER_SIZE];
	for (int i=0; i < HEADER_SIZE; i++)
	  header[i] = packet[i];

	//pega payload
	payload_size = packet_size - HEADER_SIZE;
	payload = new byte[payload_size];
	for (int i=HEADER_SIZE; i < packet_size; i++)
	  payload[i-HEADER_SIZE] = packet[i];

	//extrai infos do header
	PayloadType = header[1] & 127;
	SequenceNumber = unsigned_int(header[3]) + 256*unsigned_int(header[2]);
	TimeStamp = unsigned_int(header[7]) + 256*unsigned_int(header[6]) + 65536*unsigned_int(header[5]) + 16777216*unsigned_int(header[4]);
      }
 }

  //--------------------------
  //retorna payload
  //--------------------------
  public int getpayload(byte[] data) {

    for (int i=0; i < payload_size; i++)
      data[i] = payload[i];

    return(payload_size);
  }

  //--------------------------
  //retorna tamanho payload
  //--------------------------
  public int getpayload_length() {
    return(payload_size);
  }

  //--------------------------
  //retorna tamanho pacote total
  //--------------------------
  public int getlength() {
    return(payload_size + HEADER_SIZE);
  }

  //--------------------------
  //monta pacote pra enviar
  //--------------------------
  public int getpacket(byte[] packet)
  {
    //junta header + payload
    for (int i=0; i < HEADER_SIZE; i++)
	packet[i] = header[i];
    for (int i=0; i < payload_size; i++)
	packet[i+HEADER_SIZE] = payload[i];

    //tamanho total
    return(payload_size + HEADER_SIZE);
  }

  //--------------------------
  //timestamp
  //--------------------------

  public int gettimestamp() {
    return(TimeStamp);
  }

  //--------------------------
  //numero de sequencia
  //--------------------------
  public int getsequencenumber() {
    return(SequenceNumber);
  }

  //--------------------------
  //tipo payload
  //--------------------------
  public int getpayloadtype() {
    return(PayloadType);
  }


  //--------------------------
  //imprime header
  //--------------------------
  public void printheader()
  {
    for (int i=0; i < (HEADER_SIZE-4); i++)
      {
	for (int j = 7; j>=0 ; j--)
	  if (((1<<j) & header[i] ) != 0)
	    System.out.print("1");
	else
	  System.out.print("0");
	System.out.print(" ");
      }

    System.out.println();
  }

  //converte byte pra uint
  static int unsigned_int(int nb) {
    if (nb >= 0)
      return(nb);
    else
      return(256+nb);
  }

} 