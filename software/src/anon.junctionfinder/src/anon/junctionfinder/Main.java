package anon.junctionfinder;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import anon.commons.callgraph.CallGraph;
import anon.commons.callgraph.Method;
import anon.commons.packdepgraph.Package;
import anon.commons.packdepgraph.PackDepGraph;
import anon.commons.packgroupdepgraph.PackGroupDepGraph;
import anon.commons.packgroupdepgraph.PackageGroup;
import anon.junctionfinder.JunctionAnalyzer.Junction;

public class Main {
	
	private static final int LINE_PREFIX_STEP_SIZE = 4;
	private static final int MATRIX_COLUMN_WIDTH = 12;
	private static int linePrefixSize = 0;
	private static BufferedWriter bw;
	
	public static void main(String[] args) throws IOException {
		
		if (args.length != 1) {
			System.out.println(concatPrefix("Expected 1 argument: root folder"));
			return;
		}
		
		File rootFolder = new File(args[0]);
		
		if (!rootFolder.exists() || !rootFolder.isDirectory()) {
			System.out.println("Root folder not found");
			return;
		}
		
		bw = new BufferedWriter(new FileWriter("junctions.csv"));
		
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
		System.out.print(concatPrefix("Parsing callgraph... "));
		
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
		
		linePrefixSize += LINE_PREFIX_STEP_SIZE;
		
		for (MaliciousCombinationGenerator g 
				: MaliciousCombinationGenerator.getAllGenerators()) {
			
			System.out.println(concatPrefix(g.getDescriptor()));
			
			linePrefixSize += LINE_PREFIX_STEP_SIZE;
			
			COMB:
			while (g.hasNext()) {
				String[] mtdsOfInterestSigs = g.next();
				
				@SuppressWarnings("unchecked")
				List<Method>[] allMatchingMtds = (List<Method>[]) 
				new List[mtdsOfInterestSigs.length];
				
				for (int i=0; i < allMatchingMtds.length; i++) {
					List<Method> matches = cleanCallGraph.getMethodBySigMatch(
							mtdsOfInterestSigs[i]
					); 
					
					if (matches.size() == 0) {
						continue COMB;
					}
					
					allMatchingMtds[i] = matches;
				}
				
				int[] idxs = new int[allMatchingMtds.length]; 
				
				for (;;) {
					List<Method> mtdsOfInterest = new ArrayList<Method>();
					
					for (int i=0; i<allMatchingMtds.length; i++)
						mtdsOfInterest.add(allMatchingMtds[i].get(idxs[i]));
					
					List<Junction> junctions = new JunctionAnalyzer(
							cleanCallGraph, packDepGraph, clusterDepGraph
							).run(mtdsOfInterest.toArray(new Method[0]));
					
					if (junctions.size() > 0) {
						System.out.print(
								concatPrefix(
										"Found " + junctions.size() + " for "
								)
						);
						
						for (int i=0; i<mtdsOfInterest.size(); i++) {
							if (i > 0)
								System.out.print(" ++ ");
							
							System.out.print(mtdsOfInterest.get(i).getSignature());
						}
						
						System.out.println();

						System.out.println();
						
						linePrefixSize += LINE_PREFIX_STEP_SIZE;
						
						for (Junction j : junctions) {
							printJunctionDesc(j, mtdsOfInterest);
							
							System.out.println();
							
							System.out.println(
									concatPrefix(
											getJunctionStatisticsHeaderString(
													mtdsOfInterest.size()
													)
											)
									);
							
							System.out.println(
									concatPrefix(
											getJunctionStatisticsAsString(j)
											)
									);
							
							Package p = packDepGraph.getPackBySig(
									j.getMethod().getPackageName()
									);
							PackageGroup c = clusterDepGraph.getContainingCluster(p);
							
							bw.write(rootFolder.getName() + "|");
							bw.write(c.getPackageGroupName() + "|");
							bw.write(p.getSignature() + "|");
							bw.write(j.getMethod().getSignature() + "|");
							
							for (String s : mtdsOfInterestSigs)
								bw.write(s + "|");
							
							if (mtdsOfInterestSigs.length < 3)
								bw.write("|");
							
							bw.write(getJunctionStatisticsAsCSVString(j) + "\n");
							
							System.out.println();
						}
						
						linePrefixSize -= LINE_PREFIX_STEP_SIZE;
					}
					
					boolean carry = true;
					for (int i=0; carry && i < allMatchingMtds.length; i++) {
						idxs[i]++;
						
						if (idxs[i] == allMatchingMtds[i].size())
							idxs[i] = 0;
						else
							carry = false;
					}
					
					if (carry) break;
				}
				
				System.gc();
			}
			
			linePrefixSize -= LINE_PREFIX_STEP_SIZE;
			
			System.out.println();
		}
		
		linePrefixSize -= LINE_PREFIX_STEP_SIZE;
	}
	
	private static void printJunctionDesc(
			Junction jton, 
			List<Method> metdsOfInterest) {
		System.out.println(concatPrefix(jton.getMethod().getSignature()));
		
		for (int i=0; i<metdsOfInterest.size(); i++) {
			System.out.print(concatPrefix("TO "));
			
			System.out.println(
					concatPrefix(metdsOfInterest.get(i).getSignature())
					);
			
			System.out.println(
					concatPrefix(Integer.toString(jton.getPathsSizes()[2][i])) +
					": " +
					concatPrefix(getClusterPathAsString(jton.getClusterPaths()[i]))
					);

			System.out.println(
					concatPrefix(Integer.toString(jton.getPathsSizes()[1][i])) +
					": " +
					concatPrefix(getPackagePathAsString(jton.getPackagePaths()[i]))
					);

			System.out.println(
					concatPrefix(Integer.toString(jton.getPathsSizes()[1][i])) +
					": " +
					concatPrefix(getMethodPathAsString(jton.getMethodPaths()[i]))
					);
			
			System.out.println();
		}
	}
	
	private static String getClusterPathAsString(List<PackageGroup> path) {
		StringBuilder sb = new StringBuilder();
		
		for (int j=0; j<path.size(); j++) {
			if (j > 0)
				sb.append(" -> ");
			if (path.get(j) != null)
				sb.append(path.get(j).getPackageGroupName());
			else
				sb.append("native");
		}
		
		return sb.toString();
	}
	
	private static String getPackagePathAsString(List<Package> path) {
		StringBuilder sb = new StringBuilder();
		
		for (int j=0; j<path.size(); j++) {
			if (j > 0)
				sb.append(" -> ");
			sb.append(path.get(j).getSignature());
		}
		
		return sb.toString();
	}
	
	private static String getMethodPathAsString(List<Method> path) {
		StringBuilder sb = new StringBuilder();
		
		for (int j=0; j<path.size(); j++) {
			if (j > 0)
				sb.append(" -> ");
			sb.append(path.get(j).getSignature());
		}
		
		return sb.toString();
	}
	
	private static String getJunctionStatisticsHeaderString(int multiplier) {
		StringBuilder sb = new StringBuilder();
		
		String format = "%" + MATRIX_COLUMN_WIDTH * multiplier + "s";
		
		sb.append(String.format(format, "PATH SIZE CDG"));
		sb.append(String.format(format, "PATH SIZE PDG"));
		sb.append(String.format(format, "PATH SIZE CG"));
		
		
		sb.append(String.format(format, "INCID ABS CDG"));
		sb.append(String.format(format, "INCID ABS PDG"));
		sb.append(String.format(format, "INCID ABS CG"));
		
		sb.append(String.format(format, "INCID REL CDG"));
		sb.append(String.format(format, "INCID REL PDG"));
		sb.append(String.format(format, "INCID REL CG"));
		
		
		sb.append(String.format(format, "CONN CDG ABS"));
		sb.append(String.format(format, "CONN PDG ABS"));
		
		sb.append(String.format(format, "CONN CDG DEV"));
		sb.append(String.format(format, "CONN PDG DEV"));
		
		sb.append(String.format(format, "CONN CDG MIN"));
		sb.append(String.format(format, "CONN PDG MIN"));
		
		sb.append(String.format(format, "CONN CDG MAX"));
		sb.append(String.format(format, "CONN PDG MAX"));
		
		
		sb.append(String.format(format, "SIZE CDG ABS"));
		sb.append(String.format(format, "SIZE PDG ABS"));
		sb.append(String.format(format, "SIZE CG ABS"));
		
		sb.append(String.format(format, "SIZE CDG DEV"));
		sb.append(String.format(format, "SIZE PDG DEV"));
		sb.append(String.format(format, "SIZE CG DEV"));
		
		sb.append(String.format(format, "SIZE CDG MIN"));
		sb.append(String.format(format, "SIZE PDG MIN"));
		sb.append(String.format(format, "SIZE CG MIN"));
		
		sb.append(String.format(format, "CONN CDG MAX"));
		sb.append(String.format(format, "SIZE PDG MAX"));
		sb.append(String.format(format, "SIZE CG MAX"));
		
		return sb.toString();
	}
	
	private static String getCSVHeader() {
		StringBuilder sb = new StringBuilder();
		
		sb.append("PROJECT|");
		sb.append("CLUSTER|");
		sb.append("PACK|");
		sb.append("MTD|");
		for (int i=0; i<3; i++) sb.append("TGT" + i + "|");
		
		for (int i=0; i<3; i++) sb.append("PATH SIZE CDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("PATH SIZE PDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("PATH SIZE CG " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("INCID ABS CDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("INCID ABS PDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("INCID ABS CG " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("INCID REL CDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("INCID REL PDG " + i + "|");
		for (int i=0; i<3; i++) sb.append("INCID REL CG " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("CONN CDG AVG " + i + "|");
		for (int i=0; i<3; i++) sb.append("CONN PDG AVG " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("CONN CDG DEV " + i + "|");
		for (int i=0; i<3; i++) sb.append("CONN PDG DEV " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("CONN CDG MIN " + i + "|");
		for (int i=0; i<3; i++) sb.append("CONN PDG MIN " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("CONN CDG MAX " + i + "|");
		for (int i=0; i<3; i++) sb.append("CONN PDG MAX " + i + "|");
		
		
		for (int i=0; i<3; i++) sb.append("SIZE CDG AVG " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE PDG AVG " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE CG AVG " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("SIZE CDG DEV " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE PDG DEV " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE CG DEV " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("SIZE CDG MIN " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE PDG MIN " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE CG MIN " + i + "|");
		
		for (int i=0; i<3; i++) sb.append("SIZE CDG MAX " + i + "|");
		for (int i=0; i<3; i++) sb.append("SIZE PDG MAX " + i + "|");
		for (int i=0; i<3; i++) {
			sb.append("SIZE CG MAX " + i);
			
			if (i<2)
				sb.append("|");
		}
		
		
		return sb.toString();
	}
		
	private static String getJunctionStatisticsAsCSVString(Junction jton) {
		StringBuilder sb = new StringBuilder();
		
		fillStringSection(jton.getPathsSizes(), sb, true, false);
		fillStringSection(jton.getAbsoluteIncidences(), sb, true, false);
		fillStringSection(jton.getRelativeIncidences(), sb, true, false);
		
		Double[][][] connStats = jton.getConnectivityStatistics(); 
		
		fillStringSection(connStats[0], sb, true, false);
		fillStringSection(jton.getConnectivityStatistics()[1], sb, true, false);
		fillStringSection(jton.getConnectivityStatistics()[2], sb, true, false);
		fillStringSection(jton.getConnectivityStatistics()[3], sb, true, false);
		
		fillStringSection(jton.getSizesStatistics()[0], sb, true, false);
		fillStringSection(jton.getSizesStatistics()[1], sb, true, false);
		fillStringSection(jton.getSizesStatistics()[2], sb, true, false);
		fillStringSection(jton.getSizesStatistics()[3], sb, true, true);
		
		return sb.toString();		
	}
	
	private static String getJunctionStatisticsAsString(Junction jton) {
		StringBuilder sb = new StringBuilder();
		
		fillStringSection(jton.getPathsSizes(), sb, false, false);
		fillStringSection(jton.getAbsoluteIncidences(), sb, false, false);
		fillStringSection(jton.getRelativeIncidences(), sb, false, false);
		
		fillStringSection(jton.getConnectivityStatistics()[0], sb, false, false);
		fillStringSection(jton.getConnectivityStatistics()[1], sb, false, false);
		fillStringSection(jton.getConnectivityStatistics()[2], sb, false, false);
		fillStringSection(jton.getConnectivityStatistics()[3], sb, false, false);
		
		fillStringSection(jton.getSizesStatistics()[0], sb, false, false);
		fillStringSection(jton.getSizesStatistics()[1], sb, false, false);
		fillStringSection(jton.getSizesStatistics()[2], sb, false, false);
		fillStringSection(jton.getSizesStatistics()[3], sb, false, true);
		
		return sb.toString();
	}
	
	private static void fillStringSection(
			Object[][] matrix,
			StringBuilder sb,
			boolean csvOutput,
			boolean eol) {
		for (int i=matrix.length-1; i>=0; i--) { //graph level
			for (int j=0; j<3; j++) { //method of interest
				if (csvOutput) {
					if (j < matrix[i].length) {
						if (matrix[i][j] instanceof Integer)
							sb.append(String.format("%d", matrix[i][j]));
						else
							sb.append(String.format("%.3f", matrix[i][j]));
						
						if (i!= 0 || j!=2 || !eol)
							sb.append('|');
					} else if (!eol || i!=0) { 
						sb.append('|');
					}
				} else {
					if (j < matrix[i].length) {
						if (matrix[i][j] instanceof Integer)
							sb.append(
									String.format(
											"%" + MATRIX_COLUMN_WIDTH + "d", 
											matrix[i][j]));
						else
							sb.append(
									String.format(
											"%" + MATRIX_COLUMN_WIDTH + ".3f", 
											matrix[i][j]));
					}					
				}				
			}
		}
	}
	
	private static String concatPrefix(String s) {
		StringBuilder sb = new StringBuilder();
		
		for (int i=0; i<linePrefixSize; i++)
			sb.append(' ');
		
		sb.append(s);
		
		return sb.toString();
	}
	
}
