package anon.commons.packgroupdepgraph;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PackageGroupIndex {
	
	public static final Map<String,Integer> INDEX = new HashMap<String,Integer>();
	public static final Map<Integer,List<String>> REV_INDEX = new HashMap<Integer,List<String>>(); 
	
	static {
		BufferedReader br = null;
		try {
			br = new BufferedReader(new FileReader("index_clusters.csv"));

			//Discard first line, who cares (I'm not gonna check anything for now)
			br.readLine();

			for (String line = br.readLine(); line != null; line = br.readLine()) {
				String[] split = line.split(",");
				
				if (split.length == 2) {
					String pack = split[0];
					Integer index = Integer.parseInt(split[1]);
					
					if (!INDEX.containsKey(pack)) {
						INDEX.put(pack, index);
						
						List<String> lst = REV_INDEX.get(index);
						if (lst == null) {
							lst = new ArrayList<String>();
							REV_INDEX.put(index, lst);
						}
						lst.add(pack);
					} else {
						//TODO raise index
						System.out.println("Irregular line: " + line);
					}
				} else {
					//TODO: raise exception
					System.out.println("Irregular line: " + line);
				}
			}
				
			br.close();
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if (br != null) {
				try {
					br.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		
	}
	
}
