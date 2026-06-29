# Call Tree Security CLI

<div align="center">

![Java](https://img.shields.io/badge/Java-17-orange)
![Maven](https://img.shields.io/badge/Maven-3.8+-red)
![License](https://img.shields.io/badge/License-MIT-blue)
![Version](https://img.shields.io/badge/Version-1.0.0-green)

**Parse Java source, build method call trees, check OSV vulnerabilities, and emit HTML reports**

</div>

---

## 📋 Overview

Call Tree Security CLI is a powerful static analysis tool that helps you understand the call structure of your Java applications while identifying potential security vulnerabilities in your dependencies. It parses Java source code to build method call trees, integrates with the [Open Source Vulnerabilities (OSV)](https://osv.dev) database to check for known CVEs, and generates interactive HTML reports for visualization.

## ✨ Features

- 🔍 **Static Analysis**: Parses Java source code using ANTLR4 to extract method calls
- 🌳 **Call Tree Visualization**: Builds hierarchical call trees showing method relationships
- 🔒 **Security Scanning**: Checks external dependencies against OSV database for known vulnerabilities
- 📊 **Interactive Reports**: Generates beautiful HTML reports with network visualization
- 🎯 **Entry Point Filtering**: Filter call trees from specific entry points with configurable depth
- 📦 **Maven Integration**: Reads dependencies from `pom.xml` files
- 🎨 **Color-Coded Visualization**: Visual indicators for vulnerable libraries

## 🚀 Getting Started

### Prerequisites

- Java 17 or higher
- Maven 3.8+

### Installation

Clone the repository and build the project:

```bash
git clone <repository-url>
cd calltree-security-cli
mvn clean package
```

This will create an executable JAR file in the `target/` directory.

### Usage

```bash
java -jar target/calltree-security-cli-1.0.0.jar [options]
```

#### Required Options

- `-s, --source <directory>`: Java source root directory (required)

#### Optional Options

- `-p, --pom <file>`: Maven pom.xml for dependency resolution
- `-o, --output <file>`: Output HTML file (default: `call-tree-report.html`)
- `--entry <method>`: Entry method FQN (e.g., `com.app.Main.main`)
- `--max-depth <number>`: Max BFS depth from entry point (default: 10)
- `--skip-vuln-check`: Skip OSV vulnerability lookups
- `-h, --help`: Show help message
- `-V, --version`: Print version information

### Examples

#### Basic Usage

```bash
java -jar target/calltree-security-cli-1.0.0.jar -s ./src/main/java
```

#### With Maven Dependencies

```bash
java -jar target/calltree-security-cli-1.0.0.jar -s ./src/main/java -p ./pom.xml
```

#### Filter from Entry Point

```bash
java -jar target/calltree-security-cli-1.0.0.jar -s ./src/main/java -p ./pom.xml --entry com.example.Application.main --max-depth 5
```

#### Skip Vulnerability Check

```bash
java -jar target/calltree-security-cli-1.0.0.jar -s ./src/main/java --skip-vuln-check
```

## 📊 Output

The tool generates an interactive HTML report with:

- **Hierarchical Tree Visualization**: Interactive call tree with expand/collapse functionality
- **Vulnerability Table**: Detailed list of known vulnerabilities in dependencies
- **Color Coding**:
  - 🟢 Green: Project classes
  - 🟡 Yellow: External libraries
  - 🔴 Red: Libraries with known vulnerabilities

### Report Features

- Expand/collapse tree nodes to navigate call hierarchy
- Click nodes to select and view breadcrumb path
- Method names and line numbers displayed for each call
- CVE badges on vulnerable dependencies
- Searchable vulnerability table
- Hover tooltips with detailed information

### Sample Report Structure

```
📁 Call Tree Security Report
├── 🟢 Main Class
│   ├── 🟡 External Library
│   │   ├── 🔴 Vulnerable Library [CVE-2024-1234]
│   │   └── 🟢 Project Method
│   └── 🟢 Another Method
└── 🟢 Entry Point
    └── 🔴 Vulnerable Dependency [CVE-2024-5678]
```

### Vulnerability Indicators

| Severity | Color | Badge | Description |
|----------|-------|-------|-------------|
| Critical | 🔴 Red | CVE | High-risk vulnerabilities requiring immediate attention |
| High | 🔴 Red | CVE | Security issues that should be addressed urgently |
| Medium | 🟡 Yellow | CVE | Moderate security concerns |
| Low | 🟡 Yellow | CVE | Minor security issues |
| None | 🟢 Green | ✓ | No known vulnerabilities |

## 🏗️ Architecture

The project is structured into several key modules:

- **`com.calltree.parser`**: Java source parsing using ANTLR4
- **`com.calltree.graph`**: Call tree data structures and algorithms
- **`com.calltree.deps`**: Maven dependency resolution
- **`com.calltree.vuln`**: OSV vulnerability checking
- **`com.calltree.report`**: HTML report generation
- **`com.calltree.cli`**: Command-line interface

## � Web Coding Environment Integration

Integrate Call Tree Security CLI into your web-based development workflow to ensure vulnerability-free code before production deployment.

### Pre-Commit Hook

Add a pre-commit hook to automatically check for vulnerabilities before each commit:

```bash
#!/bin/bash
# .git/hooks/pre-commit

echo "Running Call Tree Security Check..."
java -jar tools/calltree-security-cli-1.0.0.jar -s src/main/java -p pom.xml -o target/security-report.html --skip-vuln-check

if [ $? -ne 0 ]; then
    echo "❌ Security check failed. Please review the report."
    exit 1
fi

echo "✅ Security check passed."
```

### IDE Integration

#### VS Code Extension

Create a VS Code task in `.vscode/tasks.json`:

```json
{
  "version": "2.0.0",
  "tasks": [
    {
      "label": "Security Scan",
      "type": "shell",
      "command": "java",
      "args": [
        "-jar",
        "tools/calltree-security-cli-1.0.0.jar",
        "-s",
        "${workspaceFolder}/src/main/java",
        "-p",
        "${workspaceFolder}/pom.xml",
        "-o",
        "${workspaceFolder}/security-report.html"
      ],
      "problemMatcher": [],
      "group": "build"
    }
  ]
}
```

#### IntelliJ IDEA Plugin

Configure an external tool in IntelliJ IDEA:
- **Settings → Tools → External Tools**
- **Program**: `java`
- **Arguments**: `-jar $ProjectFileDir$/tools/calltree-security-cli-1.0.0.jar -s $ProjectFileDir$/src/main/java -p $ProjectFileDir$/pom.xml -o $ProjectFileDir$/security-report.html`
- **Working directory**: `$ProjectFileDir$`

## 🔄 CI/CD Integration

### GitHub Actions

Create `.github/workflows/security-scan.yml`:

```yaml
name: Security Scan

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  security-scan:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 17
      uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'
    
    - name: Download Call Tree Security CLI
      run: |
        wget https://github.com/your-org/calltree-security-cli/releases/latest/download/calltree-security-cli-1.0.0.jar
        mv calltree-security-cli-1.0.0.jar tools/
    
    - name: Run Security Scan
      run: |
        java -jar tools/calltree-security-cli-1.0.0.jar \
          -s src/main/java \
          -p pom.xml \
          -o security-report.html
    
    - name: Upload Security Report
      uses: actions/upload-artifact@v3
      with:
        name: security-report
        path: security-report.html
    
    - name: Check for Vulnerabilities
      run: |
        if grep -q "CVE" security-report.html; then
          echo "❌ Vulnerabilities found! Check the security report."
          exit 1
        fi
        echo "✅ No vulnerabilities detected."
```

### GitLab CI

Add to `.gitlab-ci.yml`:

```yaml
security-scan:
  stage: test
  image: eclipse-temurin:17-jdk
  script:
    - wget https://github.com/your-org/calltree-security-cli/releases/latest/download/calltree-security-cli-1.0.0.jar
    - java -jar calltree-security-cli-1.0.0.jar -s src/main/java -p pom.xml -o security-report.html
    - |
      if grep -q "CVE" security-report.html; then
        echo "❌ Vulnerabilities found!"
        exit 1
      fi
  artifacts:
    paths:
      - security-report.html
    expire_in: 1 week
  only:
    - main
    - merge_requests
```

### Jenkins Pipeline

```groovy
pipeline {
    agent any
    
    stages {
        stage('Security Scan') {
            steps {
                sh '''
                    java -jar tools/calltree-security-cli-1.0.0.jar \
                      -s src/main/java \
                      -p pom.xml \
                      -o security-report.html
                '''
                
                script {
                    def report = readFile('security-report.html')
                    if (report.contains('CVE')) {
                        error "❌ Vulnerabilities detected! Check security report."
                    }
                }
            }
        }
    }
    
    post {
        always {
            archiveArtifacts artifacts: 'security-report.html'
        }
    }
}
```

## 🚀 GitOps Workflow Integration

### ArgoCD Example

Integrate security scanning into your GitOps pipeline:

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Workflow
metadata:
  name: security-scan-workflow
spec:
  entrypoint: security-scan
  templates:
  - name: security-scan
    steps:
    - - name: checkout
        template: checkout-code
      - name: scan
        template: run-security-scan
      - name: validate
        template: validate-security
  
  - name: checkout-code
    script:
      image: alpine/git
      command: [sh]
      args: [-c, "git clone https://github.com/your-org/app.git /workspace"]
  
  - name: run-security-scan
    script:
      image: eclipse-temurin:17-jdk
      command: [sh]
      args: |
        -c |
        java -jar /tools/calltree-security-cli.jar \
          -s /workspace/src/main/java \
          -p /workspace/pom.xml \
          -o /workspace/security-report.html
  
  - name: validate-security
    script:
      image: alpine/git
      command: [sh]
      args: |
        -c |
        if grep -q "CVE" /workspace/security-report.html; then
          echo "❌ Security validation failed"
          exit 1
        fi
        echo "✅ Security validation passed"
```

### Flux CD Example

Add security validation to your Flux pipeline:

```yaml
apiVersion: source.toolkit.fluxcd.io/v1beta2
kind: GitRepository
metadata:
  name: app-source
spec:
  interval: 1m
  url: https://github.com/your-org/app
  ref:
    branch: main
---
apiVersion: kustomize.toolkit.fluxcd.io/v1beta2
kind: Kustomization
metadata:
  name: app-kustomization
spec:
  interval: 5m
  path: "./k8s"
  prune: true
  sourceRef:
    kind: GitRepository
    name: app-source
  postBuild:
    substitute:
      SECURITY_STATUS: "validated"
```

## 🎯 Tool Context & Architecture

```mermaid
graph TB
    A[Developer Code] --> B[Git Push]
    B --> C[CI/CD Pipeline]
    C --> D[Call Tree Security CLI]
    D --> E[Static Analysis]
    D --> F[Dependency Scan]
    E --> G[Call Tree Generation]
    F --> H[OSV Database Check]
    H --> I[Vulnerability Detection]
    G --> J[HTML Report]
    I --> J
    J --> K{Vulnerabilities Found?}
    K -->|Yes| L[Block Deployment]
    K -->|No| M[Approve Deployment]
    L --> N[Developer Notification]
    N --> A
    M --> O[Production]
    
    style D fill:#4CAF50
    style J fill:#2196F3
    style L fill:#f44336
    style M fill:#4CAF50
    style O fill:#4CAF50
```

### Security Integration Flow

```
┌─────────────────────────────────────────────────────────────┐
│                     Development Workflow                     │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  1. Developer writes code → Git commit                     │
│     - Pre-commit hook runs security scan                    │
│     - Blocks commits with critical vulnerabilities          │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  2. Push to remote → CI/CD pipeline triggered               │
│     - GitHub Actions / GitLab CI / Jenkins                  │
│     - Runs full security analysis                           │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  3. Call Tree Security CLI Analysis                         │
│     ├─ Parse Java source code                               │
│     ├─ Build method call tree                              │
│     ├─ Extract dependencies from pom.xml                    │
│     └─ Query OSV database for CVEs                          │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  4. Generate HTML Security Report                           │
│     ├─ Hierarchical call tree visualization                 │
│     ├─ Vulnerability severity indicators                    │
│     ├─ Method-level call paths                             │
│     └─ Dependency vulnerability mapping                    │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  5. Security Validation Decision                             │
│     ├─ No vulnerabilities → Deploy to production           │
│     ├─ Low severity → Deploy with monitoring                │
│     └─ High/Critical severity → Block deployment            │
└─────────────────────────────────────────────────────────────┘
```

## �🔧 Development

### Building

```bash
mvn clean compile
```

### Running Tests

```bash
mvn test
```

### Packaging

```bash
mvn package
```

## 📝 Dependencies

- [ANTLR4](https://www.antlr.org/) - Parser generator
- [Picocli](https://picocli.info/) - Command-line interface framework
- [Jackson](https://github.com/FasterXML/jackson) - JSON processing
- [JUnit 5](https://junit.org/) - Testing framework

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## 📄 License

This project is licensed under the MIT License.

## 🙏 Acknowledgments

- [OSV](https://osv.dev) - Open Source Vulnerabilities database
- [vis-network](https://visjs.github.io/vis-network/) - Network visualization library

---

<div align="center">

**Built with ❤️ for secure Java development**

</div>
