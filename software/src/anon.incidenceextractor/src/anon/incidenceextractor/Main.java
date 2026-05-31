package anon.incidenceextractor;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import anon.commons.callgraph.CallGraph;
import anon.commons.packdepgraph.Package;
import anon.commons.packdepgraph.AppPackage;
import anon.commons.packdepgraph.Dependency;
import anon.commons.packdepgraph.PackDepGraph;
import anon.commons.packgroupdepgraph.PackGroupDepGraph;
import anon.commons.packgroupdepgraph.PackageGroup;

public class Main {
	
	private static final String[] PACKS_OF_INTEREST = new String[] {
			"java.lang",
			"java.lang.reflect",
			"java.awt",
			"javax.script",
			"java.net",
			"java.io",
			"java.nio"
	};
	
	private static BufferedWriter bw;
	
	public static void main(String[] args) throws IOException {
		if (args.length != 1) {
			System.out.println("Expected 1 argument: root folder");
			return;
		}
		
		File rootFolder = new File(args[0]);
		
		if (!rootFolder.exists() || !rootFolder.isDirectory()) {
			System.out.println("Root folder not found");
			return;
		}
		
		bw = new BufferedWriter(new FileWriter("packs_clsts_stats.csv"));
		
		bw.write(getCSVHeader() + "\n");
		
		for (File subFolder : rootFolder.listFiles()) {
			if (subFolder.isDirectory()) {
				System.out.println(subFolder.getName());
				
				treatProject(subFolder);
				
				System.gc();
			}
		}
		
		bw.close();		
	}
	
	public static void treatProject(File rootFolder) throws IOException {
		System.out.print("Parsing callgraph... ");
		
		//Build callgraph
		CallGraph fullCallGraph = CallGraph.
				fromCSVFile(
						rootFolder.getCanonicalPath() + "/methods.csv", 
						rootFolder.getCanonicalPath() + "/calls.csv"
						);
		//Remove native part
		CallGraph cleanCallGraph = fullCallGraph.
				getFilteredCallGraph();
		//Build pdg supergraph
		PackDepGraph packDepGraph = PackDepGraph.
				buildFromCallGraph(cleanCallGraph);
		//Build cdg supergraph
		PackGroupDepGraph clusterDepGraph = PackGroupDepGraph.
				buildFromPackDepGraph(packDepGraph, cleanCallGraph);
		
		System.out.println("parsed!");
		System.out.println();
		
		int projSize = 0;
		for (PackageGroup c : clusterDepGraph.getClusters())
			for (Package p : c.getPackages())
				projSize += p.getMethods().size();
			
		for (PackageGroup c : clusterDepGraph.getClusters()) {
			int clstSize = 0;
			int clstCallsSize = 0;
			int[] clstIncsAbs = new int[PACKS_OF_INTEREST.length];
			for (Package p : c.getPackages()) {
				clstSize += p.getMethods().size();

				for (Dependency d : packDepGraph.getDependenciesFrom(p.id)) {
					if (!(d.tgt instanceof AppPackage)) {
						for (int i=0; i<clstIncsAbs.length; i++) {
							if (PACKS_OF_INTEREST[i].equals(d.tgt.getSignature())) {
								clstIncsAbs[i] += d.getCallCount();
							}
						}
					}

					clstCallsSize += d.getCallCount();
				}
			}
			
			double[] clstIncsRel = new double[PACKS_OF_INTEREST.length];
			for (int i=0; i<clstIncsAbs.length; i++)
				clstIncsRel[i] = ((double) clstIncsAbs[i]) / clstCallsSize;
			
			for (Package p : c.getPackages()) {
				int packSize = p.getMethods().size();
				int packCallSize = 0;
				int[] packIncsAbs = new int[PACKS_OF_INTEREST.length];
				for (Dependency d : packDepGraph.getDependenciesFrom(p.id)) {
					packCallSize += d.getCallCount();
					
					if (!(d.tgt instanceof AppPackage)) {
						for (int i=0; i<packIncsAbs.length; i++) {
							if (PACKS_OF_INTEREST[i].equals(d.tgt.getSignature())) {
								packIncsAbs[i] += d.getCallCount();
							}
						}
					}
				}
				
				double[] packIncsRel = new double[PACKS_OF_INTEREST.length];
				for (int i=0; i<clstIncsAbs.length; i++)
					packIncsRel[i] = ((double) packIncsAbs[i]) / packCallSize;
				
				bw.write(
						getPackStatsCSVLine(
								rootFolder.getName(), 
								c.getPackageGroupName(), 
								p.getSignature(), 
								projSize,
								clstSize, 
								clstCallsSize, 
								packSize,
								packCallSize, 
								clstIncsAbs, 
								packIncsAbs,
								clstIncsRel, 
								packIncsRel
								)
				);
				bw.write('\n');
			}
		}
	}
	
	private static String getPackStatsCSVLine(
			String projName, 
			String clstName, 
			String packName,
			int projSize,
			int clstSize,
			int clstCallSize,
			int packSize,
			int packCallSize,
			int[] clstIncsAbs,
			int[] packIncsAbs,
			double[] clstIncsRel,
			double[] packIncsRel) throws IOException {
		StringBuffer sb = new StringBuffer();
		
		sb.append(projName + ";");
		sb.append(clstName + ";");
		sb.append(packName + ";");
		sb.append(projSize + ";");
		sb.append(clstSize + ";");
		sb.append(clstCallSize + ";");
		sb.append(packSize + ";");
		sb.append(packCallSize + ";");
		
		for (int i : clstIncsAbs)
			sb.append(i + ";");
		
		for (int i : packIncsAbs)
			sb.append(i + ";");
		
		for (double d : clstIncsRel)
			sb.append(String.format("%.3f", d) + ";");
		
		for (int i=0; i<packIncsRel.length; i++) {
			sb.append(String.format("%.3f", packIncsRel[i]));
			
			if (i < packIncsRel.length-1)
				sb.append(';');
		}
		
		return sb.toString();
	}
	
	private static String getCSVHeader() {
		return "proj;"
				+ "cluster;"
				+ "pack;"
				+ "proj_size;"
				+ "clst_size;"
				+ "clst_call_size;"
				+ "pack_size;"
				+ "pack_call_size;"
				+ "inc_clst_abs_java.lang;"
				+ "inc_clst_abs_java.lang.reflect;"
				+ "inc_clst_abs_java.awt;"
				+ "inc_clst_abs_javax.script;"
				+ "inc_clst_abs_java.net;"
				+ "inc_clst_abs_java.io;"
				+ "inc_clst_abs_java.nio;"
				+ "inc_pack_abs_java.lang;"
				+ "inc_pack_abs_java.lang.reflect;"
				+ "inc_pack_abs_java.awt;"
				+ "inc_pack_abs_javax.script;"
				+ "inc_pack_abs_java.net;"
				+ "inc_pack_abs_java.io;"
				+ "inc_pack_abs_java.nio;"
				+ "inc_clst_rel_java.lang;"
				+ "inc_clst_rel_java.lang.reflect;"
				+ "inc_clst_rel_java.awt;"
				+ "inc_clst_rel_javax.script;"
				+ "inc_clst_rel_java.net;"
				+ "inc_clst_rel_java.io;"
				+ "inc_clst_rel_java.nio;"
				+ "inc_pack_rel_java.lang;"
				+ "inc_pack_rel_java.lang.reflect;"
				+ "inc_pack_rel_java.awt;"
				+ "inc_pack_rel_javax.script;"
				+ "inc_pack_rel_java.net;"
				+ "inc_pack_rel_java.io;"
				+ "inc_pack_rel_java.nio";
	}
}
