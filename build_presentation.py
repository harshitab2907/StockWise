#!/usr/bin/env python3
"""
Master Presentation Builder for StockWise Continuous Evaluation-3.
Builds:
  1. G15-PID-05.pptx (using Chitkara University official template)
  2. slides.html & G15-PID-05.pdf (pixel-perfect 4:3 10in x 7.5in academic presentation)
  3. Renders each PDF page to PNG for visual verification.
"""

import os
import sys
import zipfile
import subprocess
import base64
import xml.etree.ElementTree as ET

WORKSPACE = "/Users/harshita/Desktop/java project 1"
TEMPLATE_PATH = os.path.join(WORKSPACE, "template.pptx")
OUTPUT_PPTX = os.path.join(WORKSPACE, "G15-PID-05.pptx")
OUTPUT_PDF = os.path.join(WORKSPACE, "G15-PID-05.pdf")
HTML_PATH = os.path.join(WORKSPACE, "slides.html")

# Ensure template exists
if not os.path.exists(TEMPLATE_PATH):
    uploaded = "/Users/harshita/.gemini/antigravity/brain/a1be07c6-75d8-4002-a207-67fedb870183/.user_uploaded/media_1795530397077_30b7397a.pptx"
    if os.path.exists(uploaded):
        import shutil
        shutil.copyfile(uploaded, TEMPLATE_PATH)
    else:
        print("Error: template.pptx not found!")
        sys.exit(1)

# Namespaces for PPTX
P_NS = "http://schemas.openxmlformats.org/presentationml/2006/main"
A_NS = "http://schemas.openxmlformats.org/drawingml/2006/main"
R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

def escape_xml(s):
    s = str(s).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;").replace("'", "&apos;")
    while "&amp;amp;" in s:
        s = s.replace("&amp;amp;", "&amp;")
    while "&amp;lt;" in s:
        s = s.replace("&amp;lt;", "&lt;")
    while "&amp;gt;" in s:
        s = s.replace("&amp;gt;", "&gt;")
    return s

def make_run(text, sz=1400, bold=False, italic=False, color="000000", hlink_id=None, underline=False):
    escaped_text = escape_xml(text)
    color_xml = f'<a:solidFill><a:srgbClr val="{color}"/></a:solidFill>' if color else ""
    b_attr = ' b="1"' if bold else ' b="0"'
    i_attr = ' i="1"' if italic else ' i="0"'
    u_attr = ' u="sng"' if underline else ''
    hlink_xml = f'<a:hlinkClick r:id="{hlink_id}"/>' if hlink_id else ""
    return f'<a:r><a:rPr lang="en-US" sz="{sz}"{b_attr}{i_attr}{u_attr} dirty="0">{hlink_xml}{color_xml}<a:latin typeface="Arial"/></a:rPr><a:t>{escaped_text}</a:t></a:r>'

def make_para(runs_xml, align="l", bullet=False, space_before=120, space_after=40, indent=0, mar_l=0, line_spacing=115000):
    algn_attr = f' algn="{align}"' if align else ""
    bu_xml = '<a:buFont typeface="Arial"/><a:buChar char="•"/>' if bullet else '<a:buNone/>'
    indent_attr = f' indent="-228600" marL="285750"' if bullet else (f' indent="{indent}" marL="{mar_l}"' if mar_l else '')
    spc_bef_xml = f'<a:spcBef><a:spcPts val="{space_before}"/></a:spcBef>' if space_before else ""
    spc_aft_xml = f'<a:spcAft><a:spcPts val="{space_after}"/></a:spcAft>' if space_after else ""
    ln_spc_xml = f'<a:lnSpc><a:spcPct val="{line_spacing}"/></a:lnSpc>' if line_spacing else ""
    return f'<a:p><a:pPr{algn_attr}{indent_attr}>{ln_spc_xml}{spc_bef_xml}{spc_aft_xml}{bu_xml}</a:pPr>{runs_xml}</a:p>'

# ==============================================================================
# 1. GENERATE PPTX SLIDES XML
# ==============================================================================

# --- Slide 1 XML ---
slide1_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="{A_NS}" xmlns:r="{R_NS}" xmlns:p="{P_NS}">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="3" name="Text Placeholder 2"/>
          <p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="body" idx="1"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="700000"/><a:ext cx="8229600" cy="4950000"/></a:xfrm>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {make_para(make_run("PROJECT PRESENTATION", sz=1750, bold=True, color="555555"), align="ctr", space_before=0, space_after=30)}
          {make_para(make_run("Continuous Evaluation-3  |  Programming in JAVA (25CSE0202)", sz=1300, bold=True, color="777777"), align="ctr", space_before=0, space_after=50)}
          {make_para(make_run("on", sz=1300, italic=True, color="555555"), align="ctr", space_before=0, space_after=50)}
          {make_para(make_run("StockWise — Student Inventory Demand Predictor", sz=2400, bold=True, color="C00000"), align="ctr", space_before=0, space_after=40)}
          {make_para(make_run("Smart Inventory. Smarter Decisions.   |   Project ID: G15-PID-05", sz=1350, italic=True, bold=True, color="222222"), align="ctr", space_before=0, space_after=50)}
          {make_para(make_run("GitHub Repository: ", sz=1250, bold=True, color="003366") + make_run("https://github.com/harshitab2907/StockWise", sz=1250, bold=True, color="0033CC", hlink_id="rId2", underline=True), align="ctr", space_before=0, space_after=180)}
          
          {make_para(make_run("Submitted by:                                                              Submitted to:", sz=1400, bold=True, color="000000"), align="l", space_before=120, space_after=50, mar_l=300000)}
          {make_para(make_run("• Harshita (2510990160) [Team Leader]                       Course Faculty &amp; Evaluation Committee", sz=1200, color="222222"), align="l", space_before=20, space_after=20, mar_l=300000)}
          {make_para(make_run("• Janvi (2510990150)                                                       Programming in Java (25CSE0202)", sz=1200, color="222222"), align="l", space_before=20, space_after=20, mar_l=300000)}
          {make_para(make_run("• Anmol (2510990843)                                                       Academic Year: 2026-2027", sz=1200, color="222222"), align="l", space_before=20, space_after=20, mar_l=300000)}
          {make_para(make_run("• Sidak (2510990488)", sz=1200, color="222222"), align="l", space_before=20, space_after=20, mar_l=300000)}
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="5" name="TextBox 4"/>
          <p:cNvSpPr txBox="1"/><p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="1500000" y="5850000"/><a:ext cx="6144000" cy="800000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {make_para(make_run("Department of Computer Science and Engineering,", sz=1350, bold=True, color="333333"), align="ctr", space_before=0, space_after=20)}
          {make_para(make_run("Chitkara University, Punjab", sz=1350, bold=True, color="333333"), align="ctr", space_before=0, space_after=0)}
        </p:txBody>
      </p:sp>

    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>
"""

# Slide 1 relationships (adds clickable hyperlink rId2)
slide1_rels_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink" Target="https://github.com/harshitab2907/StockWise" TargetMode="External"/>
</Relationships>
"""

# --- Slide 2 XML (Problem Statement) ---
slide2_body = (
    make_para(make_run("Key Operational Challenges in Academic Lab Inventory:", sz=1450, bold=True, color="003366"), space_before=0, space_after=60) +
    make_para(make_run("1. Inefficient Manual Tracking: ", sz=1350, bold=True, color="C00000") + 
              make_run("Lab hardware (Arduino, Raspberry Pi, sensor kits, multimeters) is traditionally logged via paper registers or disconnected spreadsheets, causing record desynchronization and unrecorded inventory loss.", sz=1300), bullet=True, space_before=60, space_after=40) +
    make_para(make_run("2. Unpredictable Demand Surges: ", sz=1350, bold=True, color="C00000") + 
              make_run("Student project deadlines, lab assessments, and hackathons trigger sudden, unforecasted demand spikes, leading to recurring stockouts that disrupt academic coursework.", sz=1300), bullet=True, space_before=60, space_after=40) +
    make_para(make_run("3. Lack of Accountable Issuance: ", sz=1350, bold=True, color="C00000") + 
              make_run("Manual component allocation without automated atomic stock verification causes duplicate allocations, phantom inventory, and complete absence of student accountability.", sz=1300), bullet=True, space_before=60, space_after=40) +
    make_para(make_run("4. Budget Wastage & Ineffective Restocking: ", sz=1350, bold=True, color="C00000") + 
              make_run("Absence of empirical consumption foresight leads to over-purchasing slow-moving items while critical high-demand components remain chronically unavailable.", sz=1300), bullet=True, space_before=60, space_after=50) +
    make_para(make_run("The StockWise Solution (Explainable Intelligence): ", sz=1350, bold=True, color="006600") +
              make_run("Academic audits demand a deterministic, mathematically transparent algorithm rather than opaque black-box machine learning models. StockWise combines atomic inventory control with an explainable 3-month moving average prediction engine.", sz=1300), bullet=True, space_before=60, space_after=20)
)

slide2_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="{A_NS}" xmlns:r="{R_NS}" xmlns:p="{P_NS}">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name="Shape 56"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="57" name="Google Shape;57;g37844a4f8ae_15_47"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="title"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="151002" y="140546"/><a:ext cx="6477000" cy="504600"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="12050" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="l"><a:buNone/></a:pPr><a:r><a:rPr lang="en-US" sz="2400" b="1" dirty="0"><a:solidFill><a:srgbClr val="003366"/></a:solidFill></a:rPr><a:t>Problem Statement</a:t></a:r></a:p>
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="58" name="Google Shape;58;g37844a4f8ae_15_47"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="sldNum" idx="12"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="6553200" y="6629400"/><a:ext cx="2133600" cy="186600"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="1900" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="r"><a:buNone/></a:pPr><a:fld id="{{00000000-1234-1234-1234-123412341234}}" type="slidenum"><a:rPr lang="en-US" sz="1100"/><a:t>2</a:t></a:fld></a:p>
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="60" name="Content Body Shape"/>
          <p:cNvSpPr txBox="1"/>
          <p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="1000000"/><a:ext cx="8229600" cy="5400000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {slide2_body}
        </p:txBody>
      </p:sp>

    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>
"""

# --- Slide 3 XML (Project Objectives and Scope) ---
slide3_left = (
    make_para(make_run("Core Objectives & Architecture:", sz=1350, bold=True, color="003366"), space_before=0, space_after=30) +
    make_para(make_run("• Modular OOP Architecture: ", sz=1200, bold=True, color="C00000") +
              make_run("4-tier design (UI, Service, Repository, Storage) with IoC via AppContext & strictly 0 external dependencies.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Inventory SKU Management: ", sz=1200, bold=True, color="C00000") +
              make_run("Item catalog with safety stock thresholds, dynamic health (IN_STOCK, LOW_STOCK, OUT_OF_STOCK), and physical audit adjustments.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Student & Demand Lifecycle: ", sz=1200, bold=True, color="C00000") +
              make_run("Unique student directory; atomic demand requests (PENDING -> ISSUED or REJECTED); atomic stock deduction prevents phantom inventory.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Comprehensive Audit Trail: ", sz=1200, bold=True, color="C00000") +
              make_run("Immutable chronological ledger tracking STOCK_ADDED, STOCK_ISSUED, STOCK_ADJUSTED, and HISTORICAL_ENTRY.", sz=1150), space_before=30, space_after=20, mar_l=180000)
)

slide3_right = (
    make_para(make_run("Demand Prediction & Scope Boundaries:", sz=1350, bold=True, color="003366"), space_before=0, space_after=30) +
    make_para(make_run("• 3-Month Moving Average: ", sz=1200, bold=True, color="C00000") +
              make_run("Calculates Predicted Demand = (Q1 + Q2 + Q3) / 3.0 using completed prior calendar months (T-3, T-2, T-1).", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Strict Historical Coverage: ", sz=1200, bold=True, color="C00000") +
              make_run("Combines historical demand records + issued student requests. Distinguishes explicit zero from missing data; flags INSUFFICIENT_HISTORY without guessing.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Restocking Support & Alerts: ", sz=1200, bold=True, color="C00000") +
              make_run("Restock = MAX(0, ceil(Predicted + SafetyStock - CurrentStock)). Flags high-demand risk when Predicted > Current Stock.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Scope & Evaluation Roadmap: ", sz=1200, bold=True, color="006600") +
              make_run("CE-3 is 100% Core Java Collections (28 unit tests, 100% pass). Repository interfaces enable plug-and-play MySQL/JDBC persistence in Eval 2 with 0 service changes.", sz=1150), space_before=30, space_after=20, mar_l=180000)
)

slide3_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="{A_NS}" xmlns:r="{R_NS}" xmlns:p="{P_NS}">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name="Shape 72"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="73" name="Google Shape;73;g37844a4f8ae_15_36"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="title"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="151002" y="140546"/><a:ext cx="6477000" cy="517434"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="12050" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="l"><a:buNone/></a:pPr><a:r><a:rPr lang="en-US" sz="2400" b="1" dirty="0"><a:solidFill><a:srgbClr val="003366"/></a:solidFill></a:rPr><a:t>Project Objectives and Scope</a:t></a:r></a:p>
        </p:txBody>
      </p:sp>

      <!-- Left Column -->
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="74" name="Left Column Shape"/>
          <p:cNvSpPr txBox="1"/>
          <p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="950000"/><a:ext cx="3950000" cy="5500000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {slide3_left}
        </p:txBody>
      </p:sp>

      <!-- Right Column -->
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="76" name="Right Column Shape"/>
          <p:cNvSpPr txBox="1"/>
          <p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="4650000" y="950000"/><a:ext cx="4050000" cy="5500000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {slide3_right}
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="75" name="SlideNum"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="sldNum" idx="12"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="6553200" y="6629400"/><a:ext cx="2133600" cy="186600"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="1900" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="r"><a:buNone/></a:pPr><a:fld id="{{00000000-1234-1234-1234-123412341234}}" type="slidenum"><a:rPr lang="en-US" sz="1100"/><a:t>3</a:t></a:fld></a:p>
        </p:txBody>
      </p:sp>

    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>
"""

# --- Slide 4 XML (Hardware and Software Interface) ---
slide4_left = (
    make_para(make_run("Hardware Interface Requirements:", sz=1350, bold=True, color="003366"), space_before=0, space_after=30) +
    make_para(make_run("• Workstation / Host Platform: ", sz=1200, bold=True, color="C00000") +
              make_run("Standard Desktop PC or Laptop running macOS, Windows 10/11, or Linux.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Processor Architecture: ", sz=1200, bold=True, color="C00000") +
              make_run("64-bit multi-core CPU (Intel Core i3/i5/i7, AMD Ryzen, or Apple Silicon M-Series).", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Primary Memory (RAM): ", sz=1200, bold=True, color="C00000") +
              make_run("Minimum 4 GB RAM (8 GB recommended for concurrent IDE development and compilation).", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Disk Storage Capacity: ", sz=1200, bold=True, color="C00000") +
              make_run("Minimum 250 MB free disk space for JDK runtime, compiled bytecode binaries, and Git logs.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Input & Display Peripherals: ", sz=1200, bold=True, color="C00000") +
              make_run("Standard physical QWERTY keyboard and display monitor (minimum 1024x768 resolution).", sz=1150), space_before=30, space_after=20, mar_l=180000)
)

slide4_right = (
    make_para(make_run("Software Interface & Technology Stack:", sz=1350, bold=True, color="003366"), space_before=0, space_after=30) +
    make_para(make_run("• Operating System: ", sz=1200, bold=True, color="006600") +
              make_run("Platform-independent bytecode execution across macOS, Windows, and Linux via JVM.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Programming Language & JVM: ", sz=1200, bold=True, color="006600") +
              make_run("Java SE 17 LTS (Core Java, standard library only; strictly 0 external JARs / libraries).", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Collections & Data Structures: ", sz=1200, bold=True, color="006600") +
              make_run("In-Memory thread-safe Java Collections (LinkedHashMap, ArrayList, TreeMap).", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Date & Calendar API: ", sz=1200, bold=True, color="006600") +
              make_run("Modern java.time API (LocalDate, YearMonth, DateTimeFormatter) for temporal modeling.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Console I/O & Formatting: ", sz=1200, bold=True, color="006600") +
              make_run("Interactive Scanner wrapped in ConsoleInput; ANSI/ASCII box tables in TableFormatter.", sz=1150), space_before=30, space_after=20, mar_l=180000) +
    make_para(make_run("• Build Automation & Testing: ", sz=1200, bold=True, color="006600") +
              make_run("Git / GitHub repo, Unix helper scripts, custom TestRunner (28 automated unit tests passed).", sz=1150), space_before=30, space_after=20, mar_l=180000)
)

slide4_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="{A_NS}" xmlns:r="{R_NS}" xmlns:p="{P_NS}">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name="Shape 99"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="100" name="Google Shape;100;g37844a4f8ae_15_18"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="title"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="151002" y="140546"/><a:ext cx="6477000" cy="517434"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="12050" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="l"><a:buNone/></a:pPr><a:r><a:rPr lang="en-US" sz="2400" b="1" dirty="0"><a:solidFill><a:srgbClr val="003366"/></a:solidFill></a:rPr><a:t>Hardware and Software Interface</a:t></a:r></a:p>
        </p:txBody>
      </p:sp>

      <!-- Left Column -->
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="102" name="Hardware Column Shape"/>
          <p:cNvSpPr txBox="1"/>
          <p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="950000"/><a:ext cx="3950000" cy="5500000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {slide4_left}
        </p:txBody>
      </p:sp>

      <!-- Right Column -->
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="103" name="Software Column Shape"/>
          <p:cNvSpPr txBox="1"/>
          <p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="4650000" y="950000"/><a:ext cx="4050000" cy="5500000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {slide4_right}
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="101" name="Google Shape;101;g37844a4f8ae_15_18"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="sldNum" idx="12"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="6553200" y="6629400"/><a:ext cx="2133600" cy="186600"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="1900" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="r"><a:buNone/></a:pPr><a:fld id="{{00000000-1234-1234-1234-123412341234}}" type="slidenum"><a:rPr lang="en-US" sz="1100"/><a:t>4</a:t></a:fld></a:p>
        </p:txBody>
      </p:sp>

    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>
"""

# --- Slide 5 XML (Thank You) ---
slide5_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="{A_NS}" xmlns:r="{R_NS}" xmlns:p="{P_NS}">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name="Shape 229"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      
      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="233" name="Google Shape;233;p43"/>
          <p:cNvSpPr txBox="1"><a:spLocks noGrp="1"/></p:cNvSpPr>
          <p:nvPr><p:ph type="sldNum" idx="12"/></p:nvPr>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="6553200" y="6583684"/><a:ext cx="2133600" cy="274316"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr spcFirstLastPara="1" wrap="square" lIns="0" tIns="1900" rIns="0" bIns="0" anchor="ctr"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          <a:p><a:pPr marL="12700" indent="0" algn="r"><a:buNone/></a:pPr><a:fld id="{{00000000-1234-1234-1234-123412341234}}" type="slidenum"><a:rPr lang="en-US" sz="1100"/><a:t>5</a:t></a:fld></a:p>
        </p:txBody>
      </p:sp>

      <p:sp>
        <p:nvSpPr>
          <p:cNvPr id="3" name="TextBox 2"/>
          <p:cNvSpPr txBox="1"/><p:nvPr/>
        </p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="1000000" y="1600000"/><a:ext cx="7144000" cy="4500000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"><a:spAutoFit/></a:bodyPr>
          <a:lstStyle/>
          {make_para(make_run("Thank You", sz=3600, bold=True, color="C00000"), align="ctr", space_before=0, space_after=50)}
          {make_para(make_run("Questions &amp; Answers  /  Viva Defense Discussion", sz=1800, bold=True, color="003366"), align="ctr", space_before=20, space_after=120)}
          {make_para(make_run("StockWise — Student Inventory Demand Predictor", sz=1600, bold=True, color="222222"), align="ctr", space_before=20, space_after=20)}
          {make_para(make_run("Smart Inventory. Smarter Decisions.", sz=1350, italic=True, color="555555"), align="ctr", space_before=10, space_after=120)}
          {make_para(make_run("Project ID: G15-PID-05  |  Continuous Evaluation-3", sz=1350, bold=True, color="C00000"), align="ctr", space_before=10, space_after=60)}
          {make_para(make_run("Team Leader: Harshita (2510990160)", sz=1300, bold=True, color="333333"), align="ctr", space_before=10, space_after=20)}
          {make_para(make_run("Team Members: Janvi (2510990150) | Anmol (2510990843) | Sidak (2510990488)", sz=1200, color="555555"), align="ctr", space_before=10, space_after=50)}
          {make_para(make_run("Department of Computer Science and Engineering, Chitkara University, Punjab", sz=1250, bold=True, color="333333"), align="ctr", space_before=20, space_after=60)}
          {make_para(make_run("GitHub Repository: ", sz=1250, bold=True, color="003366") + make_run("https://github.com/harshitab2907/StockWise", sz=1250, bold=True, color="0033CC", hlink_id="rId3", underline=True), align="ctr", space_before=20, space_after=0)}
        </p:txBody>
      </p:sp>

    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>
"""

# Slide 5 relationships (adds clickable hyperlink rId3)
slide5_rels_xml = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout2.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesSlide" Target="../notesSlides/notesSlide4.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink" Target="https://github.com/harshitab2907/StockWise" TargetMode="External"/>
</Relationships>
"""

# Rebuild PPTX zip archive
slide_replacements = {
    "ppt/slides/slide1.xml": slide1_xml,
    "ppt/slides/_rels/slide1.xml.rels": slide1_rels_xml,
    "ppt/slides/slide2.xml": slide2_xml,
    "ppt/slides/slide3.xml": slide3_xml,
    "ppt/slides/slide4.xml": slide4_xml,
    "ppt/slides/slide5.xml": slide5_xml,
    "ppt/slides/_rels/slide5.xml.rels": slide5_rels_xml,
}

print(f"Reading template from {TEMPLATE_PATH}...")
with zipfile.ZipFile(TEMPLATE_PATH, "r") as zin:
    with zipfile.ZipFile(OUTPUT_PPTX, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            if item.filename in slide_replacements:
                zout.writestr(item.filename, slide_replacements[item.filename].encode("utf-8"))
            else:
                zout.writestr(item.filename, zin.read(item.filename))

print(f"Generated successfully: {OUTPUT_PPTX} ({os.path.getsize(OUTPUT_PPTX)} bytes)")

# ==============================================================================
# 2. GENERATE SLIDES HTML & PDF
# ==============================================================================

def get_base64_image(filename):
    path = os.path.join(WORKSPACE, filename)
    if os.path.exists(path):
        with open(path, "rb") as f:
            b64 = base64.b64encode(f.read()).decode("utf-8")
            ext = filename.split(".")[-1]
            return f"data:image/{ext};base64,{b64}"
    return ""

img1_b64 = get_base64_image("image1.png")

html_content = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>StockWise — Continuous Evaluation-3 Presentation (G15-PID-05)</title>
<style>
  @page {{
    size: 10in 7.5in;
    margin: 0;
  }}
  * {{
    box-sizing: border-box;
    margin: 0;
    padding: 0;
  }}
  body {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Arial, sans-serif;
    color: #1a202c;
    background: #edf2f7;
    -webkit-print-color-adjust: exact;
  }}
  .slide {{
    width: 10in;
    height: 7.5in;
    position: relative;
    page-break-after: always;
    background: #ffffff;
    overflow: hidden;
    padding: 0.45in 0.65in;
  }}
  
  /* University Branding Header */
  .top-logo {{
    position: absolute;
    top: 0.35in;
    right: 0.65in;
    height: 0.68in;
  }}
  .slide-header {{
    position: absolute;
    top: 0.38in;
    left: 0.65in;
    font-size: 24pt;
    font-weight: 800;
    color: #003366;
    border-bottom: 3.5px solid #C00000;
    padding-bottom: 6px;
    width: 6.2in;
    letter-spacing: -0.3px;
  }}
  .slide-num {{
    position: absolute;
    bottom: 0.28in;
    right: 0.65in;
    font-size: 12pt;
    font-weight: 600;
    color: #a0aec0;
  }}
  .slide-content {{
    position: absolute;
    top: 1.32in;
    left: 0.65in;
    width: 8.7in;
    height: 5.65in;
  }}

  /* Slide 1 - Title Slide */
  .title-wrapper {{
    text-align: center;
    margin-top: 0.3in;
  }}
  .pres-badge {{
    display: inline-block;
    font-size: 14pt;
    font-weight: 800;
    color: #4a5568;
    letter-spacing: 2.5px;
    margin-bottom: 4px;
    text-transform: uppercase;
  }}
  .eval-badge {{
    font-size: 12.5pt;
    font-weight: 700;
    color: #718096;
    margin-bottom: 12px;
  }}
  .on-text {{
    font-size: 12.5pt;
    font-style: italic;
    color: #718096;
    margin-bottom: 8px;
  }}
  .proj-title {{
    font-size: 26pt;
    font-weight: 900;
    color: #C00000;
    margin-bottom: 6px;
    line-height: 1.15;
    letter-spacing: -0.5px;
  }}
  .proj-subtitle {{
    font-size: 13.5pt;
    font-weight: 700;
    color: #2d3748;
    margin-bottom: 8px;
  }}
  .proj-meta {{
    font-size: 11.5pt;
    font-weight: 600;
    color: #4a5568;
    margin-bottom: 12px;
  }}
  .meta-tag {{
    background: #fed7d7;
    color: #9b2c2c;
    padding: 3px 10px;
    border-radius: 4px;
    font-weight: 800;
    margin-left: 6px;
  }}
  .repo-bar {{
    font-size: 11.5pt;
    font-weight: 700;
    color: #003366;
    margin-bottom: 22px;
    background: #ebf8ff;
    display: inline-block;
    padding: 5px 16px;
    border-radius: 20px;
    border: 1px solid #bee3f8;
  }}
  .repo-bar a {{
    color: #2b6cb0;
    text-decoration: underline;
  }}

  /* Two Columns for Submission */
  .sub-grid {{
    display: flex;
    justify-content: space-between;
    gap: 0.35in;
    margin-top: 0.15in;
    padding: 0 0.1in;
  }}
  .sub-card {{
    flex: 1;
    background: #f7fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 12px 18px;
    font-size: 11pt;
    line-height: 1.5;
  }}
  .card-title {{
    font-size: 12pt;
    font-weight: 800;
    color: #003366;
    border-bottom: 2px solid #C00000;
    padding-bottom: 4px;
    margin-bottom: 8px;
    text-transform: uppercase;
    letter-spacing: 0.5px;
  }}
  .member-item {{
    margin-bottom: 4px;
    color: #2d3748;
  }}
  .member-item b {{
    color: #1a202c;
  }}
  .role-tag {{
    font-size: 9.5pt;
    color: #718096;
    font-style: italic;
  }}
  .leader-badge {{
    background: #feebc8;
    color: #7b341e;
    font-size: 9pt;
    padding: 1px 6px;
    border-radius: 3px;
    font-weight: 800;
    margin-left: 4px;
  }}
  .footer-center {{
    position: absolute;
    bottom: 0.28in;
    left: 0;
    width: 100%;
    text-align: center;
    font-size: 11.5pt;
    font-weight: 700;
    color: #4a5568;
    line-height: 1.35;
  }}

  /* Content Cards Layout (Slide 2) */
  .problem-grid {{
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
    margin-bottom: 12px;
  }}
  .prob-card {{
    background: #fff5f5;
    border-left: 4px solid #C00000;
    border-top: 1px solid #fed7d7;
    border-right: 1px solid #fed7d7;
    border-bottom: 1px solid #fed7d7;
    border-radius: 6px;
    padding: 10px 14px;
  }}
  .prob-header {{
    font-size: 12pt;
    font-weight: 800;
    color: #9b2c2c;
    margin-bottom: 4px;
    display: flex;
    align-items: center;
    gap: 6px;
  }}
  .prob-text {{
    font-size: 10.5pt;
    line-height: 1.4;
    color: #2d3748;
  }}
  .solution-banner {{
    background: #ebf8ff;
    border: 1px solid #bee3f8;
    border-left: 4px solid #003366;
    border-radius: 6px;
    padding: 10px 16px;
    margin-top: 4px;
  }}
  .sol-header {{
    font-size: 12pt;
    font-weight: 800;
    color: #003366;
    margin-bottom: 3px;
  }}
  .sol-text {{
    font-size: 10.5pt;
    line-height: 1.4;
    color: #2d3748;
  }}

  /* Two Column Split (Slide 3 & Slide 4) */
  .two-col-layout {{
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 14px;
    height: 100%;
  }}
  .panel-card {{
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 14px 16px;
    display: flex;
    flex-direction: column;
  }}
  .panel-title {{
    font-size: 13pt;
    font-weight: 800;
    color: #003366;
    border-bottom: 2px solid #C00000;
    padding-bottom: 5px;
    margin-bottom: 10px;
    letter-spacing: 0.2px;
  }}
  .feature-list {{
    list-style: none;
    font-size: 10.2pt;
    line-height: 1.42;
  }}
  .feature-list li {{
    position: relative;
    padding-left: 18px;
    margin-bottom: 8.5px;
    color: #2d3748;
  }}
  .feature-list li::before {{
    content: "•";
    position: absolute;
    left: 2px;
    color: #C00000;
    font-size: 15pt;
    top: -3px;
  }}
  .feature-list b {{
    color: #1a202c;
  }}
  .tag-code {{
    font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
    background: #edf2f7;
    color: #003366;
    padding: 1px 4px;
    border-radius: 3px;
    font-size: 9.5pt;
    font-weight: 700;
  }}
  .formula-box {{
    background: #f0fff4;
    border: 1px solid #c6f6d5;
    border-radius: 5px;
    padding: 6px 10px;
    margin: 4px 0 6px 0;
    font-size: 9.8pt;
    color: #22543d;
    font-weight: 600;
  }}

  /* Slide 5 Thank You */
  .ty-container {{
    text-align: center;
    margin-top: 0.4in;
  }}
  .ty-main-title {{
    font-size: 40pt;
    font-weight: 900;
    color: #C00000;
    margin-bottom: 8px;
    letter-spacing: -0.5px;
  }}
  .ty-subtitle {{
    font-size: 19pt;
    font-weight: 800;
    color: #003366;
    margin-bottom: 20px;
  }}
  .ty-card {{
    background: #f7fafc;
    border: 1px solid #e2e8f0;
    border-radius: 10px;
    padding: 16px 24px;
    max-width: 7.6in;
    margin: 0 auto;
    font-size: 11.5pt;
    line-height: 1.6;
  }}
  .ty-name {{
    font-size: 15pt;
    font-weight: 800;
    color: #1a202c;
  }}
  .ty-tagline {{
    font-size: 12pt;
    font-style: italic;
    color: #4a5568;
    margin-bottom: 10px;
  }}
  .ty-members {{
    margin: 10px 0;
    font-size: 11pt;
    color: #2d3748;
  }}
  .ty-repo {{
    margin-top: 10px;
    font-size: 11.5pt;
    font-weight: 700;
    color: #003366;
  }}
  .ty-repo a {{
    color: #2b6cb0;
    text-decoration: underline;
  }}
</style>
</head>
<body>

<!-- SLIDE 1: INTRODUCTION -->
<div class="slide">
  <img src="{img1_b64}" class="top-logo" alt="Chitkara University">
  <div class="title-wrapper">
    <div class="pres-badge">PROJECT PRESENTATION</div>
    <div class="eval-badge">Continuous Evaluation-3 &nbsp;|&nbsp; Programming in JAVA (Course Code: 25CSE0202)</div>
    <div class="on-text">on</div>
    <div class="proj-title">StockWise — Student Inventory Demand Predictor</div>
    <div class="proj-subtitle">Smart Inventory. Smarter Decisions.</div>
    <div class="proj-meta">
      Academic Year: 2026-2027 &nbsp;|&nbsp; <span class="meta-tag">Project ID: G15-PID-05</span>
    </div>
    <div class="repo-bar">
      GitHub Repository: <a href="https://github.com/harshitab2907/StockWise">https://github.com/harshitab2907/StockWise</a>
    </div>
  </div>

  <div class="sub-grid">
    <div class="sub-card">
      <div class="card-title">Submitted by:</div>
      <div class="member-item">• <b>Harshita</b> (2510990160) <span class="leader-badge">Team Leader</span> <span class="role-tag">— Demand Prediction</span></div>
      <div class="member-item">• <b>Janvi</b> (2510990150) <span class="role-tag">— Data Architecture &amp; Repositories</span></div>
      <div class="member-item">• <b>Anmol</b> (2510990843) <span class="role-tag">— Inventory &amp; Stock Alerts</span></div>
      <div class="member-item">• <b>Sidak</b> (2510990488) <span class="role-tag">— Student &amp; Demand Management</span></div>
    </div>
    <div class="sub-card">
      <div class="card-title">Submitted to:</div>
      <div class="member-item"><b>Course Faculty &amp; Evaluation Committee</b></div>
      <div class="member-item">Programming in Java (25CSE0202)</div>
      <div class="member-item">Department of Computer Science and Engineering</div>
      <div class="member-item">Chitkara University, Punjab</div>
    </div>
  </div>

  <div class="footer-center">
    Department of Computer Science and Engineering,<br>
    Chitkara University, Punjab
  </div>
</div>

<!-- SLIDE 2: PROBLEM STATEMENT -->
<div class="slide">
  <img src="{img1_b64}" class="top-logo" alt="Chitkara University">
  <div class="slide-header">Problem Statement</div>
  <div class="slide-num">2</div>

  <div class="slide-content">
    <div class="problem-grid">
      <div class="prob-card">
        <div class="prob-header">1. Inefficient Manual Tracking</div>
        <div class="prob-text">
          Departmental hardware (Arduino, Raspberry Pi, sensor packs, multimeters) is logged via paper registers or disconnected spreadsheets, leading to catalog desynchronization, lost stock, and unrecorded inventory drift.
        </div>
      </div>
      <div class="prob-card">
        <div class="prob-header">2. Unpredictable Demand Surges</div>
        <div class="prob-text">
          Student project submission deadlines, practical lab exams, and hackathons cause sudden demand spikes, resulting in unexpected stockouts that disrupt ongoing academic coursework.
        </div>
      </div>
      <div class="prob-card">
        <div class="prob-header">3. Zero Accountable Issuance</div>
        <div class="prob-text">
          Manual allocation without atomic stock checks leads to duplicate allocations, phantom inventory, and zero accountability regarding which student is holding specific departmental assets.
        </div>
      </div>
      <div class="prob-card">
        <div class="prob-header">4. Budget Wastage &amp; Stock Mismatches</div>
        <div class="prob-text">
          Without empirical consumption forecasting, departmental budgets are wasted stockpiling slow-moving items while high-demand prototyping components run dry.
        </div>
      </div>
    </div>

    <div class="solution-banner">
      <div class="sol-header">The StockWise Solution (Explainable &amp; Atomic Intelligence):</div>
      <div class="sol-text">
        Academic audits demand a deterministic, mathematically transparent forecasting algorithm rather than opaque black-box machine learning models. <b>StockWise</b> bridges this operational gap by integrating a centralized single-source inventory ledger with an explainable <b>3-month moving average prediction engine</b> and dynamic restocking intelligence.
      </div>
    </div>
  </div>
</div>

<!-- SLIDE 3: PROJECT OBJECTIVES AND SCOPE -->
<div class="slide">
  <img src="{img1_b64}" class="top-logo" alt="Chitkara University">
  <div class="slide-header">Project Objectives and Scope</div>
  <div class="slide-num">3</div>

  <div class="slide-content">
    <div class="two-col-layout">
      <!-- Left Column: Core Architecture & Implemented Modules -->
      <div class="panel-card">
        <div class="panel-title">Core Objectives &amp; Implemented Modules</div>
        <ul class="feature-list">
          <li><b>Modular Core Java 17 Architecture:</b> 4-tier design (UI, Service, Repository, Storage) leveraging OOP encapsulation, custom exceptions, and Inversion of Control via <span class="tag-code">AppContext</span> with <b>zero external libraries</b>.</li>
          <li><b>Inventory Management:</b> Full SKU lifecycle tracking safety stock thresholds, dynamic health (<span class="tag-code">IN_STOCK</span>, <span class="tag-code">LOW_STOCK</span>, <span class="tag-code">OUT_OF_STOCK</span>), restock replenishment, and audit adjustments.</li>
          <li><b>Student &amp; Demand Management:</b> Enrolled student directory with unique roll numbers/emails; atomic request workflow (<span class="tag-code">PENDING</span> &rarr; stock check &rarr; <span class="tag-code">ISSUED</span>; or <span class="tag-code">REJECTED</span> with reason; never modifies stock on reject).</li>
          <li><b>Stock History &amp; Audit Trail:</b> Immutable transaction ledger logging all events (<span class="tag-code">STOCK_ADDED</span>, <span class="tag-code">STOCK_ISSUED</span>, <span class="tag-code">STOCK_ADJUSTED</span>, <span class="tag-code">HISTORICAL_ENTRY</span>).</li>
          <li><b>Executive Dashboard &amp; Analytics:</b> Real-time KPI aggregation and formatted ASCII reports (<span class="tag-code">ReportService</span>).</li>
        </ul>
      </div>

      <!-- Right Column: Prediction Engine & Scope Boundaries -->
      <div class="panel-card">
        <div class="panel-title">Explainable Prediction &amp; Scope Roadmap</div>
        <ul class="feature-list">
          <li><b>3-Month Moving Average Algorithm:</b> Forecasts target month consumption from completed prior calendar months:
            <div class="formula-box">Predicted Demand = (Q<sub>T-3</sub> + Q<sub>T-2</sub> + Q<sub>T-1</sub>) / 3.0</div>
          </li>
          <li><b>Strict Coverage Validation:</b> Aggregates historical records + issued demands. Distinguishes explicit zero (holiday) from missing data; flags <span class="tag-code">INSUFFICIENT_HISTORY</span> without guessing.</li>
          <li><b>Dynamic Restocking Support:</b>
            <div class="formula-box">Restock = MAX(0, &lceil;Predicted + Safety Stock - Current Stock&rceil;)</div>
            Flags <span class="tag-code">HIGH DEMAND</span> warning when Predicted Demand &gt; Current Stock.
          </li>
          <li><b>Scope Boundaries (Evaluation 1 vs. Evaluation 2):</b>
            <br>• <i>CE-3 (Current):</i> In-memory thread-safe Java Collections, interactive console UI, 28/28 automated unit tests (100% pass).
            <br>• <i>Eval 2 Milestone:</i> Repository contracts allow plug-and-play MySQL/JDBC persistence with zero changes to business services.
          </li>
        </ul>
      </div>
    </div>
  </div>
</div>

<!-- SLIDE 4: HARDWARE AND SOFTWARE INTERFACE -->
<div class="slide">
  <img src="{img1_b64}" class="top-logo" alt="Chitkara University">
  <div class="slide-header">Hardware and Software Interface</div>
  <div class="slide-num">4</div>

  <div class="slide-content">
    <div class="two-col-layout">
      <!-- Left Column: Hardware Interface -->
      <div class="panel-card">
        <div class="panel-title">Hardware Interface Requirements</div>
        <ul class="feature-list">
          <li><b>Client Workstation / Target Host:</b> Standard Desktop PC or Laptop running macOS, Windows 10/11, or Linux distribution.</li>
          <li><b>Processor Architecture:</b> 64-bit multi-core CPU (Intel Core i3/i5/i7, AMD Ryzen, or Apple Silicon M-Series).</li>
          <li><b>Primary Memory (RAM):</b> Minimum 4 GB RAM (8 GB recommended for concurrent IDE operation, JVM bytecode compilation, and test suite execution).</li>
          <li><b>Secondary Disk Storage:</b> Minimum 250 MB free disk space for JDK runtime environment, compiled class binaries, and Git version control logs.</li>
          <li><b>Input &amp; Output Peripherals:</b> Standard physical QWERTY keyboard and display monitor (minimum 1024x768 resolution for formatted 80–120 column terminal output).</li>
        </ul>
      </div>

      <!-- Right Column: Software Interface & Tech Stack -->
      <div class="panel-card">
        <div class="panel-title">Software Interface &amp; Technology Stack</div>
        <ul class="feature-list">
          <li><b>Operating System:</b> Platform-independent execution via standard Java bytecode across macOS, Windows, and Linux.</li>
          <li><b>Programming Language:</b> Java SE 17 LTS (Core Java, Object-Oriented Principles, strictly <b>0 external JARs or dependencies</b>).</li>
          <li><b>Java Virtual Machine (JVM):</b> OpenJDK 17+ / Oracle HotSpot 64-Bit Server VM.</li>
          <li><b>Collections &amp; Data Structures:</b> In-Memory thread-safe Java Collections (<span class="tag-code">LinkedHashMap</span> for insertion-order indexing, <span class="tag-code">ArrayList</span> for lists, <span class="tag-code">TreeMap</span> for sorted aggregation).</li>
          <li><b>Date &amp; Calendar API:</b> Modern thread-safe <span class="tag-code">java.time</span> package (<span class="tag-code">LocalDate</span>, <span class="tag-code">YearMonth</span>, <span class="tag-code">DateTimeFormatter</span>).</li>
          <li><b>I/O &amp; Testing Automation:</b> Standard console I/O wrapped in <span class="tag-code">ConsoleInput</span>, ASCII tables in <span class="tag-code">TableFormatter</span>, Git repository, and custom <span class="tag-code">TestRunner</span> (28/28 automated unit tests).</li>
        </ul>
      </div>
    </div>
  </div>
</div>

<!-- SLIDE 5: THANK YOU -->
<div class="slide">
  <img src="{img1_b64}" class="top-logo" alt="Chitkara University">
  <div class="slide-num">5</div>

  <div class="slide-content">
    <div class="ty-container">
      <div class="ty-main-title">Thank You</div>
      <div class="ty-subtitle">Questions &amp; Answers &nbsp;/&nbsp; Viva Defense Discussion</div>
      
      <div class="ty-card">
        <div class="ty-name">StockWise — Student Inventory Demand Predictor</div>
        <div class="ty-tagline">Smart Inventory. Smarter Decisions.</div>
        <div style="margin-bottom: 8px;">
          <span class="meta-tag">Project ID: G15-PID-05</span> &nbsp;|&nbsp; <b>Continuous Evaluation-3 (CE-3)</b>
        </div>
        
        <div class="ty-members">
          <div style="margin-bottom: 4px;"><b>Team Leader:</b> Harshita (2510990160)</div>
          <div style="color:#4a5568;"><b>Team Members:</b> Janvi (2510990150) &nbsp;|&nbsp; Anmol (2510990843) &nbsp;|&nbsp; Sidak (2510990488)</div>
        </div>
        
        <div style="font-weight:700; color:#2d3748; margin-top: 10px;">
          Department of Computer Science and Engineering, Chitkara University, Punjab
        </div>
        
        <div class="ty-repo">
          GitHub Repository: <a href="https://github.com/harshitab2907/StockWise">https://github.com/harshitab2907/StockWise</a>
        </div>
      </div>
    </div>
  </div>
</div>

</body>
</html>
"""

with open(HTML_PATH, "w", encoding="utf-8") as f:
    f.write(html_content)

print(f"Generated {HTML_PATH}")

# Convert HTML to PDF via Headless Chrome
print("Converting to PDF via Chrome headless...")
chrome_cmd = [
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    "--headless",
    "--disable-gpu",
    "--no-sandbox",
    f"--user-data-dir=/tmp/chrome_pdf_user_{os.getpid()}",
    f"--print-to-pdf={OUTPUT_PDF}",
    "--print-to-pdf-no-header",
    HTML_PATH
]

res = subprocess.run(chrome_cmd, capture_output=True, text=True)
if os.path.exists(OUTPUT_PDF):
    print(f"SUCCESS: Generated {OUTPUT_PDF} ({os.path.getsize(OUTPUT_PDF)} bytes)")
else:
    print(f"FAILED to generate PDF: {res.stderr}")
    sys.exit(1)

# Render PDF pages to PNG using Quartz for verification
print("Rendering PDF pages to PNG for visual inspection...")
import Quartz
from CoreFoundation import NSURL

def render_pdf_to_images(pdf_path, output_prefix):
    url = NSURL.fileURLWithPath_(pdf_path)
    pdf = Quartz.CGPDFDocumentCreateWithURL(url)
    if not pdf:
        print("Failed to load PDF in Quartz")
        return
    num_pages = Quartz.CGPDFDocumentGetNumberOfPages(pdf)
    print(f"Total pages rendered: {num_pages}")
    for i in range(1, num_pages + 1):
        page = Quartz.CGPDFDocumentGetPage(pdf, i)
        rect = Quartz.CGPDFPageGetBoxRect(page, Quartz.kCGPDFMediaBox)
        width = int(rect.size.width * 1.5)
        height = int(rect.size.height * 1.5)
        
        cs = Quartz.CGColorSpaceCreateDeviceRGB()
        ctx = Quartz.CGBitmapContextCreate(None, width, height, 8, width * 4, cs, Quartz.kCGImageAlphaPremultipliedLast)
        Quartz.CGContextSetRGBFillColor(ctx, 1.0, 1.0, 1.0, 1.0)
        Quartz.CGContextFillRect(ctx, Quartz.CGRectMake(0, 0, width, height))
        
        Quartz.CGContextSaveGState(ctx)
        Quartz.CGContextScaleCTM(ctx, 1.5, 1.5)
        Quartz.CGContextDrawPDFPage(ctx, page)
        Quartz.CGContextRestoreGState(ctx)
        
        image = Quartz.CGBitmapContextCreateImage(ctx)
        dest_url = NSURL.fileURLWithPath_(f"{output_prefix}_page_{i}.png")
        dest = Quartz.CGImageDestinationCreateWithURL(dest_url, "public.png", 1, None)
        Quartz.CGImageDestinationAddImage(dest, image, None)
        Quartz.CGImageDestinationFinalize(dest)
        print(f"Rendered page {i} to {output_prefix}_page_{i}.png")

render_pdf_to_images(OUTPUT_PDF, "/tmp/final_slide")
print("ALL GENERATIONS COMPLETED SUCCESSFULLY!")
