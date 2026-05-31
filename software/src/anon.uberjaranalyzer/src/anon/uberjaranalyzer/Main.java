package anon.uberjaranalyzer;

import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Iterator;

import com.ibm.wala.classLoader.IMethod;
import com.ibm.wala.ipa.callgraph.AnalysisCacheImpl;
import com.ibm.wala.ipa.callgraph.AnalysisOptions;
import com.ibm.wala.ipa.callgraph.AnalysisScope;
import com.ibm.wala.ipa.callgraph.CGNode;
import com.ibm.wala.ipa.callgraph.CallGraph;
import com.ibm.wala.ipa.callgraph.CallGraphBuilder;
import com.ibm.wala.ipa.callgraph.CallGraphBuilderCancelException;
import com.ibm.wala.ipa.callgraph.ContextSelector;
import com.ibm.wala.ipa.callgraph.IAnalysisCacheView;
import com.ibm.wala.ipa.callgraph.InterfaceImplementationOptions;
import com.ibm.wala.ipa.callgraph.MethodTargetSelector;
import com.ibm.wala.ipa.callgraph.UninitializedFieldHelperOptions;
import com.ibm.wala.ipa.callgraph.AnalysisOptions.ReflectionOptions;
import com.ibm.wala.ipa.callgraph.impl.AllApplicationEntrypoints;
import com.ibm.wala.ipa.callgraph.propagation.InstanceKey;
import com.ibm.wala.ipa.callgraph.propagation.SSAContextInterpreter;
import com.ibm.wala.ipa.cha.ClassHierarchy;
import com.ibm.wala.ipa.cha.ClassHierarchyException;
import com.ibm.wala.ipa.cha.ClassHierarchyFactory;
import com.ibm.wala.ipa.cha.IClassHierarchy;
import com.ibm.wala.ssa.SSAInvokeInstruction;
import com.ibm.wala.types.ClassLoaderReference;
import com.ibm.wala.types.TypeReference;
import com.ibm.wala.util.MonitorUtil.IProgressMonitor;
import com.ibm.wala.util.config.AnalysisScopeReader;
import com.ibm.wala.util.config.FileOfClasses;

import edu.kit.joana.api.sdg.SDGConfig;
import edu.kit.joana.util.Stubs;
import edu.kit.joana.util.io.IOFactory;
import edu.kit.joana.wala.core.ExternalCallCheck;
import edu.kit.joana.wala.core.SDGBuilder.ExceptionAnalysis;
import edu.kit.joana.wala.core.SDGBuilder.FieldPropagation;
import edu.kit.joana.wala.core.SDGBuilder.PointsToPrecision;
import edu.kit.joana.wala.flowless.pointsto.AliasGraph.MayAliasGraph;
import edu.kit.joana.wala.flowless.spec.java.ast.MethodInfo;
import edu.kit.joana.wala.util.WALAUtils;
import edu.kit.joana.wala.util.pointsto.WalaPointsToUtil;

public class Main {
	
	public static void main(String[] args) 
			throws IllegalArgumentException, 
			CallGraphBuilderCancelException, 
			ClassHierarchyException,
			IOException 
	{
		String workFolder = args[1];
		
		File inputFile = new File(workFolder + "uber.jar");
		
		System.out.println(inputFile.getCanonicalPath());
		
		if (!inputFile.exists())
			throw new IllegalArgumentException("Non-existent file");
		
		SDGConfig cfg = createDefaultConfig(
				inputFile,
				Stubs.JRE_16);
		
		AnalysisScope scope = setUpAnalysisScope(
				cfg.getStubs(),
				cfg.getExclusions(),
				cfg.getClassPath(),
				cfg.getThirdPartyLibsPath(),
				cfg.getClasspathAddEntriesFromMANIFEST());
		
		ClassHierarchy cha = ClassHierarchyFactory.make(scope);
		
		AnalysisOptions options = createAnalysisOptions(
				//entry, 
				cha, 
				scope, 
				cfg.getFieldHelperOptions(), 
				createExternalCallCheck(cha), 
				null);
		
		CallGraphBuilder<InstanceKey> cgb = instantiateCallgraphBuilder(
				options,
				cfg.getPointsToPrecision(), 
				new AnalysisCacheImpl(),
				cha,
				scope,
				cfg.getStubs().getNativeSpecClassLoader(), 
				cfg.getContextSelector(),
				null);
		
		callgraph = cgb.makeCallGraph(
				options, new IProgressMonitor() {

					@Override
					public void beginTask(String task, int totalWork) {
						System.out.println(task + " " + totalWork);
					}

					@Override
					public void subTask(String subTask) {
						System.out.println(subTask);
					}

					@Override
					public void cancel() {
						System.out.println("cancel");
					}

					@Override
					public boolean isCanceled() {
						return false;
					}

					@Override
					public void done() {
						System.out.println("done");
					}

					@Override
					public void worked(int units) {
						System.out.println("done: " + units);
					}

					@Override
					public String getCancelMessage() {
						return null;
					}
					
				});
		
		System.out.println("No of nodes: " + callgraph.getNumberOfNodes());
		
		methodsFileBW = new BufferedWriter(
				new FileWriter(new File(workFolder + "/methods.csv"))
				);
		callsFileBW = new BufferedWriter(
				new FileWriter(new File(workFolder + "/calls.csv"))
				);
		
		methodsFileBW.write("Id,Context,Classloader,Signature\n");
		callsFileBW.write("Source,Target\n");
		
		for (CGNode n : callgraph) {
			String classLoad = n.getMethod().getReference().getDeclaringClass().
					getClassLoader().toString().split(" ")[0].replace(" ", "");
			
			methodsFileBW.write(
					n.getGraphNodeId() + "," +
					n.getContext() + "," +
					classLoad + "," +						
					n.getMethod().getSignature() + "\n"
		    );
			
			Iterator<CGNode> edges = callgraph.getSuccNodes(n);
			while(edges.hasNext()) {
				CGNode neigh = edges.next();
				
				callsFileBW.write(
						n.getGraphNodeId() + "," + neigh.getGraphNodeId() + "\n"
				);
			}
		}
		
		methodsFileBW.close();
		callsFileBW.close();
	}
	
	private static CallGraph callgraph = null;
	private static BufferedWriter methodsFileBW;
	private static BufferedWriter callsFileBW;
	
	private static SDGConfig createDefaultConfig(
			File binDir, 
			//String entryMethod, 
			Stubs jreStubs)
	{
		SDGConfig config = new SDGConfig(
				binDir.getAbsolutePath(),
				null,
				jreStubs
		);
		
		config.setComputeInterferences(false);
		config.setExceptionAnalysis(ExceptionAnalysis.INTERPROC);
		config.setFieldPropagation(FieldPropagation.OBJ_GRAPH);
		config.setPointsToPrecision(PointsToPrecision.INSTANCE_BASED);
		
		return config;
	}
	
	public static AnalysisScope setUpAnalysisScope(
			Stubs stubs,
			String exclusions,
			String classPath,
			String thirdPartyLibPath,
			boolean classpathAddEntriesFromMANIFEST)
	throws IOException 
	{
	 	com.ibm.wala.ipa.callgraph.impl.Util.setNativeSpec(
	 			stubs.getNativeSpecFile()
	 			);

		AnalysisScope scope;

		assert stubs != null;
		String[] stubPaths = stubs.getPaths();
		if (stubPaths.length > 0) {
			assert stubs != Stubs.NO_STUBS;
			scope = AnalysisScope.createJavaAnalysisScope();
			for (String stub : stubPaths) {
				scope.addToScope(
						ClassLoaderReference.Primordial, 
						WALAUtils.findJarModule(null, stub)
						);
			}
		} else {
			assert stubs == Stubs.NO_STUBS;
			scope = AnalysisScopeReader.makePrimordialScope(null);
		}

		scope.setExclusions(
				new FileOfClasses(
						new ByteArrayInputStream(
								IOFactory.createUTF8Bytes(exclusions)
								)
						)
				);

	    AnalysisScopeReader.addClassPathToScope(
	    		classPath, 
	    		scope, 
	    		scope.getLoader(AnalysisScope.APPLICATION), 
	    		classpathAddEntriesFromMANIFEST);
	    if (thirdPartyLibPath != null) {
	    	AnalysisScopeReader.addClassPathToScope(
	    			thirdPartyLibPath, 
	    			scope, 
	    			scope.getLoader(AnalysisScope.EXTENSION), 
	    			classpathAddEntriesFromMANIFEST);
	    }
	    
	    return scope;
	}	
	
	private static ExternalCallCheck createExternalCallCheck(
			ClassHierarchy cha) 
	{
		return new ExternalCallCheck() {

			@Override
			public boolean isCallToModule(SSAInvokeInstruction invk) {
				return false;
			}

			@Override
			public void registerAliasContext(
					SSAInvokeInstruction invk, 
					int callNodeId, 
					MayAliasGraph context) {
			}

			@Override
			public void setClassHierarchy(IClassHierarchy cha) {
			}

			@Override
			public MethodInfo checkForModuleMethod(IMethod im) {
				return null;
			}

			@Override
			public boolean resolveReflection() {
				return cha.lookupClass(TypeReference.JavaLangReflectMethod) != null
						&& cha.lookupClass(TypeReference.JavaLangReflectConstructor) != null;
			}
		};
	}
	
	private static AnalysisOptions createAnalysisOptions(
			IClassHierarchy cha,
			AnalysisScope scope,
			UninitializedFieldHelperOptions fieldHelperOptions,
			ExternalCallCheck ext,
			MethodTargetSelector methodTargetSelector) 
	{
		AnalysisOptions options = new AnalysisOptions(
				scope,
				new AllApplicationEntrypoints(scope, cha),
				fieldHelperOptions,
				InterfaceImplementationOptions.createEmpty()
				);
		
		if (ext != null && ext.resolveReflection()) {
			options.setReflectionOptions(ReflectionOptions.NONE);
		} else {
			options.setReflectionOptions(ReflectionOptions.NONE);
		}
		
		if (methodTargetSelector != null) {
			options.setSelector(methodTargetSelector);
		}

		return options;
	}

	private static CallGraphBuilder<InstanceKey> instantiateCallgraphBuilder(
			AnalysisOptions options,
			PointsToPrecision pts,
			IAnalysisCacheView cache,
			IClassHierarchy cha,
			AnalysisScope scope,
			ClassLoader nativeSpecClassLoader,
			ContextSelector additionalContextSelector,
			SSAContextInterpreter additionalContextInterpreter) 
	{		
		CallGraphBuilder<InstanceKey> cgb = null;
		
		switch (pts) {
		case RTA: // Rapid Type Analysis
			// Maybe UNSOUND - WALAs implementation looks suspicious.
			// Its also less precise and slower (blows up dynamic calls) as 
			//TYPE (0-CFA). Its just here for academic purposes.
			cgb = WalaPointsToUtil.makeRTA(
					options, cache, cha, scope, 
					nativeSpecClassLoader
					);
			break;
		case TYPE_BASED: // 0-CFA
			// Fastest option.
			cgb = WalaPointsToUtil.makeContextFreeType(options, cache, 
					cha, scope, additionalContextSelector, 
					additionalContextInterpreter, 
					nativeSpecClassLoader);
			break;
		case INSTANCE_BASED: // 0-1-CFA
			// Best bang for buck
			cgb = WalaPointsToUtil.makeContextSensSite(options, cache, 
					cha, scope, additionalContextSelector, 
					additionalContextInterpreter, 
					nativeSpecClassLoader);
			break;
		case N1_OBJECT_SENSITIVE:
			throw new IllegalArgumentException("Not available for Callgraph "
					+ "building");
			// Receiver context is limited to 1-level. 
			// Uses 1-CFA as fallback for static methods.
//			options.filter = new ObjSensZeroXCFABuilder.DefaultMethodFilter() {
//				@Override
//				public boolean restrictToOneLevelObjectSensitivity(final IMethod m) {
//					return true;
//				}
//			};
//			cgb = WalaPointsToUtil.makeObjectSens(options, cfg.cache, cfg.cha, cfg.scope,
//					cfg.additionalContextSelector, cfg.additionalContextInterpreter, cfg.nativeSpecClassLoader);
//			break;
		case OBJECT_SENSITIVE:
			throw new IllegalArgumentException("Not available for Callgraph "
					+ "building");
			// Very precise for OO heavy code - best option for really precise analysis.
			// Unlimited receiver context for application code, 1-level receiver context for library code. 
			// Uses n-CFA as fallback for static methods. Customizable: Provide objSensFilter to specify 'n' for fallback
			// n-CFA and filter for methods where object-sensitivity should be engaged. Default 'n = 1'.
//			cgb = WalaPointsToUtil.makeObjectSens(options, cfg.cache, cfg.cha, cfg.scope,
//					cfg.additionalContextSelector, cfg.additionalContextInterpreter, cfg.nativeSpecClassLoader);
//			break;
		case UNLIMITED_OBJECT_SENSITIVE:
			throw new IllegalArgumentException("Not available for Callgraph "
					+ "building");
			// Very precise for OO heavy code, but also very slow.
			// Unlimited receiver context for the whole code - application as well as library. 
			// Uses 1-CFA as fallback for static methods.
//			options.filter = new ObjSensZeroXCFABuilder.DefaultMethodFilter() {
//				@Override
//				public boolean restrictToOneLevelObjectSensitivity(final IMethod m) {
//					return false;
//				}
//			};
//			cgb = WalaPointsToUtil.makeObjectSens(options, cfg.cache, cfg.cha, cfg.scope,
//					cfg.additionalContextSelector, cfg.additionalContextInterpreter, cfg.nativeSpecClassLoader);
//			break;
		case N1_CALL_STACK: // 1-CFA
			// Slower as 0-1-CFA, yet few precision improvements
			cgb = WalaPointsToUtil.makeNCallStackSens(1, options, cache, cha, scope,
					additionalContextSelector, additionalContextInterpreter, nativeSpecClassLoader);
			break;
		case N2_CALL_STACK: // 2-CFA
			// Slow, but precise
			cgb = WalaPointsToUtil.makeNCallStackSens(2, options, cache, cha, scope,
					additionalContextSelector, additionalContextInterpreter, nativeSpecClassLoader);
			break;
		case N3_CALL_STACK: // 3-CFA
			// Very slow and little bit more precise. Not much improvement over 2-CFA.
			cgb = WalaPointsToUtil.makeNCallStackSens(3, options, cache, cha, scope,
					additionalContextSelector, additionalContextInterpreter, nativeSpecClassLoader);
			break;
		case CUSTOM:
			throw new IllegalArgumentException("Not available for Callgraph "
					+ "building");
//			cgb = cfg.customCGBFactory.createCallGraphBuilder(options, cfg.cache, cfg.cha, cfg.scope, cfg.additionalContextSelector, cfg.additionalContextInterpreter);
		}
		
		return cgb;
	}

}
