/*
 * Replace the following string of 0s with your student number
 * 000000000
 */
import java.io.*;
import java.net.*;

public class Protocol {

	static final String  NORMAL_MODE="nm"   ;         // normal transfer mode: (for Part 1 and 2)
	static final String	 TIMEOUT_MODE ="wt"  ;        // timeout transfer mode: (for Part 3)
	static final String	 LOST_MODE ="wl"  ;           // lost Ack transfer mode: (for Part 4)
	static final int DEFAULT_TIMEOUT =1000  ;         // default timeout in milliseconds (for Part 3)
	static final int DEFAULT_RETRIES =4  ;            // default number of consecutive retries (for Part 3)
	public static final int MAX_Segment_SIZE = 4096;  //the max segment size that can be used when creating the received packet's buffer

	/*
	 * The following attributes control the execution of the transfer protocol and provide access to the 
	 * resources needed for the transfer 
	 * 
	 */ 

	private InetAddress ipAddress;      // the address of the server to transfer to. This should be a well-formed IP address.
	private int portNumber; 		    // the  port the server is listening on
	private DatagramSocket socket;      // the socket that the client binds to

	private File inputFile;            // the client-side CSV file that has the readings to transfer  
	private String outputFileName ;    // the name of the output file to create on the server to store the readings
	private int maxPatchSize;		   // the patch size - no of readings to be sent in the payload of a single Data segment

	private Segment dataSeg   ;        // the protocol Data segment for sending Data segments (with payload read from the csv file) to the server 
	private Segment ackSeg  ;          // the protocol Ack segment for receiving ACK segments from the server

	private int timeout;              // the timeout in milliseconds to use for the protocol with timeout (for Part 3)
	private int maxRetries;           // the maximum number of consecutive retries (retransmissions) to allow before exiting the client (for Part 3)(This is per segment)
	private int currRetry;            // the current number of consecutive retries (retransmissions) following an Ack loss (for Part 3)(This is per segment)

	private int fileTotalReadings;    // number of all readings in the csv file
	private int sentReadings;         // number of readings successfully sent and acknowledged
	private int totalSegments;        // total segments that the client sent to the server

	// Shared Protocol instance so Client and Server access and operate on the same values for the protocol’s attributes (the above attributes).
	public static Protocol instance = new Protocol();

	/**************************************************************************************************************************************
	 **************************************************************************************************************************************
	 * For this assignment, you have to implement the following methods:
	 *		sendMetadata()
	 *      readandSend()
	 *      receiveAck()
	 *      startTimeoutWithRetransmission()
	 *		receiveWithAckLoss()
	 * Do not change any method signatures, and do not change any other methods or code provided.
	 ***************************************************************************************************************************************
	 **************************************************************************************************************************************/
	/* 
	 * This method sends protocol metadata to the server.
	 * See coursework specification for full details.	
	 */
	public void sendMetadata() {
		// count total readings in CSV
		try (BufferedReader br = new BufferedReader(new FileReader(inputFile))) {
			int count = 0; // initialise counter
			while (br.readLine() != null) {
				count++; // count each line
			}
			fileTotalReadings = count; // store readings
			System.out.println("CLIENT: Total readings: " + fileTotalReadings);
		} catch (IOException e) {
			System.out.println("CLIENT: Error reading CSV file: " + e.getMessage()); // error message
			if (socket != null) socket.close(); // close socket
			return;
		}

		// retrieve patch size and output file name
		int patchSize = maxPatchSize;
		String outFileName = outputFileName;

		// create payload
		String payload = fileTotalReadings + "," + outputFileName + "," + maxPatchSize;

		// create Meta segment
		Segment metaSeg = new Segment();
		metaSeg.setType(SegmentType.Meta);
		metaSeg.setSeqNum(0);
		metaSeg.setPayLoad(payload);

		// send Meta segment
		try {
			// convert segment to bytes
			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			ObjectOutputStream oos = new ObjectOutputStream(baos);
			oos.writeObject(metaSeg);
			oos.flush();
			byte[] data = baos.toByteArray();

			// create packet
			DatagramPacket packet = new DatagramPacket(data, data.length, ipAddress, portNumber);
			socket.send(packet);
			System.out.println("CLIENT: Metadata sent: " + payload);
		} catch (IOException e) {
			System.out.println("CLIENT: Error sending metadata: " + e.getMessage()); // error message
			if (socket != null) socket.close(); // close socket
		}
	}


	/* 
	 * This method read and send the next data segment (dataSeg) to the server. 
	 * See coursework specification for full details.
	 */
	public void readAndSend() { 
		try (BufferedReader br = new BufferedReader(new FileReader(inputFile))) {
			String line;
			int count = 0; // count readings in segment
			int linesToSkip = sentReadings; // skip sent readings
			StringBuilder payloadBuilder = new StringBuilder(); // build payload

			// skip sent lines
			for (int i = 0; i < linesToSkip; i++) {
				br.readLine();
			}

			// read up to maxPatchSize
			while ((line = br.readLine()) != null && count < maxPatchSize) {
				if (count > 0) payloadBuilder.append(";"); // separate readings with ";"
				payloadBuilder.append(line.trim());
				count++;
			}

			if (count == 0) {
				System.out.println("CLIENT: Nothing to send");
				return;
			}

			String payload = payloadBuilder.toString(); // convert to string

			// create new data segment
			dataSeg = new Segment();
			dataSeg.setType(SegmentType.Data); // type data
			dataSeg.setSeqNum(totalSegments % 2 == 0 ? 1 : 0); // alternate between 0 and 1
			dataSeg.setPayLoad(payload); // set payload
			dataSeg.setSize(payload.length()); // payload size
			dataSeg.setChecksum((int) dataSeg.calculateChecksum()); // calculate checksum

			// convert segment to bytes
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			ObjectOutputStream oos = new ObjectOutputStream(bos);
			oos.writeObject(dataSeg);
			oos.flush();
			byte[] data = bos.toByteArray();

			// create and send packet
			DatagramPacket packet = new DatagramPacket(data, data.length, ipAddress, portNumber);
			socket.send(packet);

			// update counter
			sentReadings += count;
			totalSegments ++;

			// print status
			System.out.println("CLIENT: Send: DATA [SEQ#" + dataSeg.getSeqNum() + "]"
					+ " (size:" + dataSeg.getSize()
					+ ", crc:" + dataSeg.getChecksum()
					+ ", content:" + payload + ")");

		} catch (IOException e) {
			System.out.println("CLIENT: Error sending data segment: " + e.getMessage()); // error message
			if (socket != null) socket.close();
		}
	}

	/*
	 * This method receives the current Ack segment (ackSeg) from the server
	 * See coursework specification for full details.
	 */
	public boolean receiveAck() {
		System.exit(0);
		return false;
	}

	/*
	 * This method starts a timer and does re-transmission of the Data segment
	 * See coursework specification for full details.
	 */
	public void startTimeoutWithRetransmission()   {
		System.exit(0);
	}


	/*
	 * This method is used by the server to receive the Data segment in Lost Ack mode
	 * See coursework specification for full details.
	 */
	public void receiveWithAckLoss(DatagramSocket serverSocket, float loss)  {
		System.exit(0);
	}


	/*************************************************************************************************************************************
	 **************************************************************************************************************************************
	 **************************************************************************************************************************************
	These methods are implemented for you .. Do NOT Change them 
	 **************************************************************************************************************************************
	 **************************************************************************************************************************************
	 **************************************************************************************************************************************/	 
	/* 
	 * This method initialises ALL the 14 attributes needed to allow the Protocol methods to work properly
	 */
	public void initProtocol(String hostName , String portNumber, String fileName, String outputFileName, String batchSize) throws UnknownHostException, SocketException {
		instance.ipAddress = InetAddress.getByName(hostName);
		instance.portNumber = Integer.parseInt(portNumber);
		instance.socket = new DatagramSocket();

		instance.inputFile = checkFile(fileName); //check if the CSV file does exist
		instance.outputFileName =  outputFileName;
		instance.maxPatchSize= Integer.parseInt(batchSize);

		instance.dataSeg = new Segment(); //initialise the data segment for sending readings to the server
		instance.ackSeg = new Segment();  //initialise the ack segment for receiving Acks from the server

		instance.fileTotalReadings = 0;
		instance.sentReadings=0;
		instance.totalSegments =0;

		instance.timeout = DEFAULT_TIMEOUT;
		instance.maxRetries = DEFAULT_RETRIES;
		instance.currRetry = 0;
	}


	/* 
	 * check if the csv file does exist before sending it 
	 */
	private static File checkFile(String fileName)
	{
		File file = new File(fileName);
		if(!file.exists()) {
			System.out.println("CLIENT: File does not exists"); 
			System.out.println("CLIENT: Exit .."); 
			System.exit(0);
		}
		return file;
	}

	/* 
	 * returns true with the given probability to simulate network errors (Ack loss)(for Part 4)
	 */
	private static Boolean isLost(float prob) 
	{ 
		double randomValue = Math.random();  //0.0 to 99.9
		return randomValue <= prob;
	}

	/* 
	 * getter and setter methods	 *
	 */
	public String getOutputFileName() {
		return outputFileName;
	} 

	public void setOutputFileName(String outputFileName) {
		this.outputFileName = outputFileName;
	} 

	public int getMaxPatchSize() {
		return maxPatchSize;
	} 

	public void setMaxPatchSize(int maxPatchSize) {
		this.maxPatchSize = maxPatchSize;
	} 

	public int getFileTotalReadings() {
		return fileTotalReadings;
	} 

	public void setFileTotalReadings(int fileTotalReadings) {
		this.fileTotalReadings = fileTotalReadings;
	}

	public void setDataSeg(Segment dataSeg) {
		this.dataSeg = dataSeg;
	}

	public void setAckSeg(Segment ackSeg) {
		this.ackSeg = ackSeg;
	}

	public void setCurrRetry(int currRetry) {
		this.currRetry = currRetry;
	}

}
